package demo.collection.container;

import demo.collection.application.ports.input.message.listener.CollectionMessageListener;
import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.collection.domain.exception.CollectionDomainException;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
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
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

class CollectionConfigurationTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    private AnnotationConfigApplicationContext collectionContext(ValidatorFactory factory) {
        var context = new AnnotationConfigApplicationContext();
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
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = collectionContext(factory)) {
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var service = context.getBean(CollectionApplicationService.class);
            var approvals = context.getBean(CollectionMessageListener.class);
            var flow = UUID.randomUUID();
            var id = new CollectionId(UUID.randomUUID());
            service.collect(new CollectionApplicationService.CollectionCommand(flow, id, new ProductMarketId("A", "001"),
                    TradeType.BUYING, new Money(BigDecimal.TEN), now, now.plusSeconds(60)));
            var request = new CollectionMessageListener.ApprovalRequest(flow, UUID.randomUUID(),
                    new ReplacementId(UUID.randomUUID()), id, 0);
            assertAll(
                    () -> assertThrows(ConstraintViolationException.class, () -> approvals.approveReplacement(request)),
                    () -> assertEquals(List.of(), sql.queryForList("select status from replacement_approval", String.class)),
                    () -> assertEquals(0, sql.queryForObject("select count(*) from replacement_outbox", Integer.class)));

            service.updateItem(new CollectionApplicationService.UpdateItemCommand(
                    flow, id, new ItemId(UUID.randomUUID())));
            service.updateItem(new CollectionApplicationService.UpdateItemCommand(
                    UUID.randomUUID(), id, new ItemId(UUID.randomUUID())));
            assertEquals(2, service.findCollection(id).orElseThrow().revision());
            var stale = new CollectionMessageListener.ApprovalRequest(flow, UUID.randomUUID(),
                    new ReplacementId(UUID.randomUUID()), id, 1);
            approvals.approveReplacement(stale);
            assertEquals(List.of("FAILED"), sql.queryForList("select status from replacement_approval", String.class));
            assertEquals(3, sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }

    @Test
    void replayKeepsTheIdentifiedCollectionAndCorrectionsNeedANewId() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = collectionContext(factory)) {
            var service = context.getBean(CollectionApplicationService.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var id = new CollectionId(UUID.randomUUID());
            var flow = UUID.randomUUID();
            var market = new ProductMarketId("A", "001");
            var buy = TradeType.BUYING;
            var price = new Money(BigDecimal.TEN);
            var start = now.plusNanos(123);
            var end = start.plusSeconds(60);
            var original = new CollectionCommand(flow, id, market, buy, price, start, end);
            var receipt = service.collect(original);
            service.updateItem(new CollectionApplicationService.UpdateItemCommand(flow, id, new ItemId(UUID.randomUUID())));
            var identified = service.findCollection(id).orElseThrow();
            assertEquals(receipt, service.collect(new CollectionCommand(UUID.randomUUID(), id, market, buy, price, start, end)));

            var corrected = new Money(BigDecimal.ONE);
            for (var conflict : List.of(
                    new CollectionCommand(flow, id, new ProductMarketId("B", "001"), buy, price, start, end),
                    new CollectionCommand(flow, id, new ProductMarketId("A", "002"), buy, price, start, end),
                    new CollectionCommand(flow, id, market, TradeType.SELLING, price, start, end),
                    new CollectionCommand(flow, id, market, buy, corrected, start, end),
                    new CollectionCommand(flow, id, market, buy, price, start.plusNanos(1), end),
                    new CollectionCommand(flow, id, market, buy, price, start, end.plusNanos(1)))) {
                assertThrows(CollectionDomainException.class, () -> service.collect(conflict), conflict::toString);
            }
            var next = new CollectionId(UUID.randomUUID());
            var correction = new CollectionCommand(UUID.randomUUID(), next, market, buy, corrected, start.plusSeconds(1), end);
            assertEquals(receipt.productId(), service.collect(correction).productId());
            assertEquals(corrected, service.findCollection(next).orElseThrow().price());
            assertEquals(receipt, service.collect(original));
            assertEquals(identified, service.findCollection(id).orElseThrow());
            assertEquals(1, sql.queryForObject("select count(*) from products", Integer.class));
            assertEquals(1, sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }

    @Test
    void rollsBackIdentificationAndApprovalWhenPublicationCannotBeStored() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = collectionContext(factory)) {
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var service = context.getBean(CollectionApplicationService.class);
            assertThrows(ConstraintViolationException.class, () -> service.collect(null));
            assertThrows(ConstraintViolationException.class, () -> service.findCollection(new CollectionId(null)));
            var flow = UUID.randomUUID();
            var id = new CollectionId(UUID.randomUUID());
            var cmd = new CollectionApplicationService.CollectionCommand(flow, id, new ProductMarketId("A", "001"),
                    TradeType.BUYING, new Money(BigDecimal.TEN), now, now.plusSeconds(60));
            var invalid = new CollectionApplicationService.CollectionCommand(flow, id, cmd.marketId(),
                    TradeType.BUYING, new Money(BigDecimal.ZERO), now, now);
            var error = assertThrows(ConstraintViolationException.class, () -> service.collect(invalid));
            assertEquals(2, error.getConstraintViolations().size());
            var unmarked = new CollectionApplicationService.CollectionCommand(flow, id, new ProductMarketId(" ", "001"),
                    cmd.tradeType(), cmd.price(), cmd.collectedAt(), cmd.validUntil());
            assertThrows(ConstraintViolationException.class, () -> service.collect(unmarked));
            var unidentified = new CollectionApplicationService.CollectionCommand(flow, id, new ProductMarketId("A", " "),
                    cmd.tradeType(), cmd.price(), cmd.collectedAt(), cmd.validUntil());
            assertThrows(ConstraintViolationException.class, () -> service.collect(unidentified));
            assertEquals(0, sql.queryForObject("select count(*) from products", Integer.class));
            assertTrue(service.findCollection(id).isEmpty());
            assertEquals(service.collect(cmd), service.collect(cmd));
            var item = new CollectionApplicationService.UpdateItemCommand(flow, id, new ItemId(UUID.randomUUID()));
            sql.execute("alter table replacement_outbox add constraint stop_request check (1 = 0)");
            assertThrows(DataIntegrityViolationException.class, () -> service.updateItem(item));
            assertEquals(0, service.findCollection(id).orElseThrow().revision());
            sql.execute("alter table replacement_outbox drop constraint stop_request");
            service.updateItem(item);
            assertEquals(1, service.findCollection(id).orElseThrow().revision());
            sql.execute("alter table replacement_outbox add constraint stop_reply check (saga_id is null)");
            var approvals = context.getBean(CollectionMessageListener.class);
            var request = new CollectionMessageListener.ApprovalRequest(flow, UUID.randomUUID(),
                    new ReplacementId(UUID.randomUUID()), id, 1);
            assertThrows(DataIntegrityViolationException.class, () -> approvals.approveReplacement(request));
            assertEquals(0, sql.queryForObject("select count(*) from replacement_approval", Integer.class));
            sql.execute("alter table replacement_outbox drop constraint stop_reply");
            approvals.approveReplacement(request);
            approvals.approveReplacement(request);
            assertEquals(1, sql.queryForObject("select count(*) from replacement_approval", Integer.class));
            assertEquals(2, sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }

    @Test
    void replaysCancellationBySagaButRejectsANewCancellationOfTheSameApproval() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = collectionContext(factory)) {
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var service = context.getBean(CollectionApplicationService.class);
            var approvals = context.getBean(CollectionMessageListener.class);
            var flow = UUID.randomUUID();
            var id = new CollectionId(UUID.randomUUID());
            var replacement = new ReplacementId(UUID.randomUUID());
            service.collect(new CollectionApplicationService.CollectionCommand(flow, id, new ProductMarketId("A", "001"),
                    TradeType.BUYING, new Money(BigDecimal.TEN), now, now.plusSeconds(60)));
            service.updateItem(new CollectionApplicationService.UpdateItemCommand(flow, id, new ItemId(UUID.randomUUID())));
            approvals.approveReplacement(new CollectionMessageListener.ApprovalRequest(
                    flow, UUID.randomUUID(), replacement, id, 1));
            var cancel = new CollectionMessageListener.ApprovalRequest(flow, UUID.randomUUID(), replacement, id, 1);
            approvals.cancelReplacement(cancel);
            String reply = "select message_id, cast(payload as varchar), outbox_status from replacement_outbox where saga_id = ?";
            var original = sql.queryForMap(reply, cancel.sagaId());
            assertEquals(1, sql.update("update replacement_outbox set outbox_status = 'COMPLETED' where saga_id = ?",
                    cancel.sagaId()));
            approvals.cancelReplacement(cancel);
            assertEquals(original, sql.queryForMap(reply, cancel.sagaId()));
            assertEquals("CANCELLED", sql.queryForObject("select status from replacement_approval", String.class));

            approvals.cancelReplacement(new CollectionMessageListener.ApprovalRequest(
                    flow, UUID.randomUUID(), replacement, id, 1));
            assertEquals("FAILED", sql.queryForObject("select status from replacement_approval", String.class));
            assertEquals(4, sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }
}
