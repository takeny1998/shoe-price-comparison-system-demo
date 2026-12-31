package demo.collection.container;

import static org.junit.jupiter.api.Assertions.*;

import demo.collection.application.ports.input.message.listener.CollectionMessageListener;
import demo.collection.application.ports.input.message.listener.CollectionMessageListener.ApprovalRequest;
import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionFindResult;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionReceipt;
import demo.collection.application.ports.input.service.CollectionApplicationService.UpdateItemCommand;
import demo.collection.domain.exception.CollectionDomainException;
import demo.common.domain.exception.InvalidPricePeriodException;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

class CollectionConfigurationTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    private AnnotationConfigApplicationContext collectionContext(ValidatorFactory factory) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(Clock.class, () -> clock);
        context.registerBean(MessageBus.class, () -> new MemoryMessageBus());
        context.registerBean(ValidatorFactory.class, () -> factory);
        context.registerBean(Validator.class, () -> factory.getValidator());
        context.register(CollectionConfiguration.class);
        context.refresh();
        return context;
    }

    @Test
    void distinguishesUnidentifiedInputFromAStaleApproval() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = collectionContext(factory)) {
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            CollectionApplicationService service = context.getBean(CollectionApplicationService.class);
            CollectionMessageListener approvals = context.getBean(CollectionMessageListener.class);
            UUID flow = UUID.randomUUID();
            CollectionId id = new CollectionId(UUID.randomUUID());
            service.collect(
                    CollectionApplicationService.CollectionCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .marketCode("A")
                            .marketProductCode("001")
                            .tradeType(TradeType.BUYING)
                            .price(BigDecimal.TEN)
                            .collectedAt(now)
                            .validUntil(now.plusSeconds(60))
                            .build());
            ApprovalRequest request =
                    CollectionMessageListener.ApprovalRequest.builder()
                            .flowId(flow)
                            .sagaId(UUID.randomUUID())
                            .replacementId(new ReplacementId(UUID.randomUUID()))
                            .collectionId(id)
                            .revision(0)
                            .build();
            assertAll(
                    () ->
                            assertThrows(
                                    ConstraintViolationException.class,
                                    () -> approvals.approveReplacement(request)),
                    () ->
                            assertEquals(
                                    List.of(),
                                    sql.queryForList(
                                            "select status from replacement_approval",
                                            String.class)),
                    () ->
                            assertEquals(
                                    0,
                                    sql.queryForObject(
                                            "select count(*) from replacement_outbox",
                                            Integer.class)));

            service.updateItem(
                    CollectionApplicationService.UpdateItemCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .itemId(new ItemId(UUID.randomUUID()))
                            .build());
            service.updateItem(
                    CollectionApplicationService.UpdateItemCommand.builder()
                            .flowId(UUID.randomUUID())
                            .collectionId(id)
                            .itemId(new ItemId(UUID.randomUUID()))
                            .build());
            assertEquals(2, service.findCollection(id).orElseThrow().revision());
            ApprovalRequest stale =
                    CollectionMessageListener.ApprovalRequest.builder()
                            .flowId(flow)
                            .sagaId(UUID.randomUUID())
                            .replacementId(new ReplacementId(UUID.randomUUID()))
                            .collectionId(id)
                            .revision(1)
                            .build();
            approvals.approveReplacement(stale);
            assertEquals(
                    List.of("FAILED"),
                    sql.queryForList("select status from replacement_approval", String.class));
            assertEquals(
                    3,
                    sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }

    @Test
    void replayKeepsTheIdentifiedCollectionAndCorrectionsNeedANewId() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = collectionContext(factory)) {
            CollectionApplicationService service = context.getBean(CollectionApplicationService.class);
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            CollectionId id = new CollectionId(UUID.randomUUID());
            UUID flow = UUID.randomUUID();
            ProductMarketId market = new ProductMarketId("A", "001");
            TradeType buy = TradeType.BUYING;
            Money price = new Money(BigDecimal.TEN);
            Instant start = now.plusNanos(123);
            Instant end = start.plusSeconds(60);
            CollectionCommand original =
                    CollectionCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .marketCode(market.marketCode())
                            .marketProductCode(market.marketProductCode())
                            .tradeType(buy)
                            .price(price.amount())
                            .collectedAt(start)
                            .validUntil(end)
                            .build();
            CollectionReceipt receipt = service.collect(original);
            service.updateItem(
                    CollectionApplicationService.UpdateItemCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .itemId(new ItemId(UUID.randomUUID()))
                            .build());
            CollectionFindResult identified = service
                    .findCollection(id)
                    .orElseThrow();
            assertEquals(
                    receipt,
                    service.collect(
                            CollectionCommand.builder()
                                    .flowId(UUID.randomUUID())
                                    .collectionId(id)
                                    .marketCode(market.marketCode())
                                    .marketProductCode(market.marketProductCode())
                                    .tradeType(buy)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build()));

            Money corrected = new Money(BigDecimal.ONE);
            for (CollectionCommand conflict :
                    List.of(
                            CollectionCommand.builder()
                                    .flowId(flow)
                                    .collectionId(id)
                                    .marketCode("B")
                                    .marketProductCode("001")
                                    .tradeType(buy)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CollectionCommand.builder()
                                    .flowId(flow)
                                    .collectionId(id)
                                    .marketCode("A")
                                    .marketProductCode("002")
                                    .tradeType(buy)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CollectionCommand.builder()
                                    .flowId(flow)
                                    .collectionId(id)
                                    .marketCode(market.marketCode())
                                    .marketProductCode(market.marketProductCode())
                                    .tradeType(TradeType.SELLING)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CollectionCommand.builder()
                                    .flowId(flow)
                                    .collectionId(id)
                                    .marketCode(market.marketCode())
                                    .marketProductCode(market.marketProductCode())
                                    .tradeType(buy)
                                    .price(corrected.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CollectionCommand.builder()
                                    .flowId(flow)
                                    .collectionId(id)
                                    .marketCode(market.marketCode())
                                    .marketProductCode(market.marketProductCode())
                                    .tradeType(buy)
                                    .price(price.amount())
                                    .collectedAt(start.plusNanos(1))
                                    .validUntil(end)
                                    .build(),
                            CollectionCommand.builder()
                                    .flowId(flow)
                                    .collectionId(id)
                                    .marketCode(market.marketCode())
                                    .marketProductCode(market.marketProductCode())
                                    .tradeType(buy)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end.plusNanos(1))
                                    .build())) {
                assertThrows(CollectionDomainException.class, () -> service.collect(conflict), conflict::toString);
            }
            CollectionId next = new CollectionId(UUID.randomUUID());
            CollectionCommand correction =
                    CollectionCommand.builder()
                            .flowId(UUID.randomUUID())
                            .collectionId(next)
                            .marketCode(market.marketCode())
                            .marketProductCode(market.marketProductCode())
                            .tradeType(buy)
                            .price(corrected.amount())
                            .collectedAt(start.plusSeconds(1))
                            .validUntil(end)
                            .build();
            assertEquals(receipt.productId(), service.collect(correction).productId());
            assertEquals(corrected, service.findCollection(next).orElseThrow().price());
            assertEquals(receipt, service.collect(original));
            assertEquals(identified, service.findCollection(id).orElseThrow());
            assertEquals(1, sql.queryForObject("select count(*) from products", Integer.class));
            assertEquals(
                    1,
                    sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }

    @Test
    void rollsBackIdentificationAndApprovalWhenPublicationCannotBeStored() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = collectionContext(factory)) {
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            CollectionApplicationService service = context.getBean(CollectionApplicationService.class);
            assertThrows(ConstraintViolationException.class, () -> service.collect(null));
            assertThrows(ConstraintViolationException.class, () -> service.findCollection(new CollectionId(null)));
            UUID flow = UUID.randomUUID();
            CollectionId id = new CollectionId(UUID.randomUUID());
            CollectionCommand cmd =
                    CollectionApplicationService.CollectionCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .marketCode("A")
                            .marketProductCode("001")
                            .tradeType(TradeType.BUYING)
                            .price(BigDecimal.TEN)
                            .collectedAt(now)
                            .validUntil(now.plusSeconds(60))
                            .build();
            CollectionCommand invalid =
                    CollectionApplicationService.CollectionCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .marketCode(cmd.marketCode())
                            .marketProductCode(cmd.marketProductCode())
                            .tradeType(TradeType.BUYING)
                            .price(BigDecimal.ZERO)
                            .collectedAt(now)
                            .validUntil(now)
                            .build();
            ConstraintViolationException error =
                    assertThrows(
                            ConstraintViolationException.class, () -> service.collect(invalid));
            assertEquals(1, error.getConstraintViolations().size());
            assertThrows(InvalidPricePeriodException.class,
                    () -> service.collect(invalid.toBuilder().price(BigDecimal.ONE).build()));
            CollectionCommand unmarked =
                    CollectionApplicationService.CollectionCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .marketCode(" ")
                            .marketProductCode("001")
                            .tradeType(cmd.tradeType())
                            .price(cmd.price())
                            .collectedAt(cmd.collectedAt())
                            .validUntil(cmd.validUntil())
                            .build();
            assertThrows(ConstraintViolationException.class, () -> service.collect(unmarked));
            CollectionCommand unidentified =
                    CollectionApplicationService.CollectionCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .marketCode("A")
                            .marketProductCode(" ")
                            .tradeType(cmd.tradeType())
                            .price(cmd.price())
                            .collectedAt(cmd.collectedAt())
                            .validUntil(cmd.validUntil())
                            .build();
            assertThrows(ConstraintViolationException.class, () -> service.collect(unidentified));
            assertEquals(0, sql.queryForObject("select count(*) from products", Integer.class));
            assertTrue(service.findCollection(id).isEmpty());
            assertEquals(service.collect(cmd), service.collect(cmd));
            UpdateItemCommand item =
                    CollectionApplicationService.UpdateItemCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .itemId(new ItemId(UUID.randomUUID()))
                            .build();
            sql.execute("alter table replacement_outbox add constraint stop_request check (1 = 0)");
            assertThrows(DataIntegrityViolationException.class, () -> service.updateItem(item));
            assertEquals(0, service.findCollection(id).orElseThrow().revision());
            sql.execute("alter table replacement_outbox drop constraint stop_request");
            service.updateItem(item);
            assertEquals(1, service.findCollection(id).orElseThrow().revision());
            sql.execute(
                    "alter table replacement_outbox add constraint stop_reply check (saga_id is"
                        + " null)");
            CollectionMessageListener approvals = context.getBean(CollectionMessageListener.class);
            ApprovalRequest request =
                    CollectionMessageListener.ApprovalRequest.builder()
                            .flowId(flow)
                            .sagaId(UUID.randomUUID())
                            .replacementId(new ReplacementId(UUID.randomUUID()))
                            .collectionId(id)
                            .revision(1)
                            .build();
            assertThrows(DataIntegrityViolationException.class, () -> approvals.approveReplacement(request));
            assertEquals(
                    0,
                    sql.queryForObject("select count(*) from replacement_approval", Integer.class));
            sql.execute("alter table replacement_outbox drop constraint stop_reply");
            approvals.approveReplacement(request);
            approvals.approveReplacement(request);
            assertEquals(
                    1,
                    sql.queryForObject("select count(*) from replacement_approval", Integer.class));
            assertEquals(
                    2,
                    sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }

    @Test
    void replaysCancellationBySagaButRejectsANewCancellationOfTheSameApproval() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = collectionContext(factory)) {
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            CollectionApplicationService service = context.getBean(CollectionApplicationService.class);
            CollectionMessageListener approvals = context.getBean(CollectionMessageListener.class);
            UUID flow = UUID.randomUUID();
            CollectionId id = new CollectionId(UUID.randomUUID());
            ReplacementId replacement = new ReplacementId(UUID.randomUUID());
            service.collect(
                    CollectionApplicationService.CollectionCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .marketCode("A")
                            .marketProductCode("001")
                            .tradeType(TradeType.BUYING)
                            .price(BigDecimal.TEN)
                            .collectedAt(now)
                            .validUntil(now.plusSeconds(60))
                            .build());
            service.updateItem(
                    CollectionApplicationService.UpdateItemCommand.builder()
                            .flowId(flow)
                            .collectionId(id)
                            .itemId(new ItemId(UUID.randomUUID()))
                            .build());
            approvals.approveReplacement(
                    CollectionMessageListener.ApprovalRequest.builder()
                            .flowId(flow)
                            .sagaId(UUID.randomUUID())
                            .replacementId(replacement)
                            .collectionId(id)
                            .revision(1)
                            .build());
            ApprovalRequest cancel =
                    CollectionMessageListener.ApprovalRequest.builder()
                            .flowId(flow)
                            .sagaId(UUID.randomUUID())
                            .replacementId(replacement)
                            .collectionId(id)
                            .revision(1)
                            .build();
            assertThrows(
                    CollectionDomainException.class,
                    () ->
                            approvals.cancelReplacement(
                                    CollectionMessageListener.ApprovalRequest.builder()
                                            .flowId(flow)
                                            .sagaId(UUID.randomUUID())
                                            .replacementId(replacement)
                                            .collectionId(new CollectionId(UUID.randomUUID()))
                                            .revision(1)
                                            .build()));
            assertThrows(
                    CollectionDomainException.class,
                    () ->
                            approvals.cancelReplacement(
                                    CollectionMessageListener.ApprovalRequest.builder()
                                            .flowId(flow)
                                            .sagaId(UUID.randomUUID())
                                            .replacementId(replacement)
                                            .collectionId(id)
                                            .revision(2)
                                            .build()));
            assertEquals(
                    "APPROVED",
                    sql.queryForObject("select status from replacement_approval", String.class));
            assertEquals(
                    2,
                    sql.queryForObject("select count(*) from replacement_outbox", Integer.class));

            approvals.cancelReplacement(cancel);
            String reply =
                    "select message_id, cast(payload as varchar), outbox_status from"
                        + " replacement_outbox where saga_id = ?";
            Map<String, Object> original = sql.queryForMap(reply, cancel.sagaId());
            assertEquals(
                    1,
                    sql.update(
                            "update replacement_outbox set outbox_status = 'COMPLETED' where"
                                + " saga_id = ?",
                            cancel.sagaId()));
            approvals.cancelReplacement(cancel);
            assertEquals(original, sql.queryForMap(reply, cancel.sagaId()));
            assertEquals(
                    "CANCELLED",
                    sql.queryForObject("select status from replacement_approval", String.class));

            approvals.cancelReplacement(
                    CollectionMessageListener.ApprovalRequest.builder()
                            .flowId(flow)
                            .sagaId(UUID.randomUUID())
                            .replacementId(replacement)
                            .collectionId(id)
                            .revision(1)
                            .build());
            assertEquals(
                    "FAILED",
                    sql.queryForObject("select status from replacement_approval", String.class));
            assertEquals(
                    4,
                    sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }
}
