package demo.replacement.container;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import demo.common.domain.exception.InvalidPricePeriodException;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.common.messaging.MessageEnvelope;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxScheduler;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.ApprovalResponse;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.CreationRequest;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.UpdateResponse;
import demo.replacement.application.ports.input.service.ReplacementApplicationService;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.replacement.domain.exception.ReplacementNotFoundException;
import demo.replacement.domain.valueobject.ReplacementStatus;
import demo.replacement.messaging.listener.memory.CollectionApprovalResponseMemoryListener;
import demo.replacement.messaging.listener.memory.UpdateResponseMemoryListener;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

class ReplacementConfigurationTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    private AnnotationConfigApplicationContext replacementContext(ValidatorFactory factory, MessageBus bus) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(Clock.class, () -> clock);
        context.registerBean(MessageBus.class, () -> bus);
        context.registerBean(ValidatorFactory.class, () -> factory);
        context.registerBean(Validator.class, () -> factory.getValidator());
        context.register(ReplacementConfiguration.class);
        context.refresh();
        return context;
    }

    private ReplacementMessageListener.CreationRequest replacementRequest(long revision, Instant validUntil) {
        return ReplacementMessageListener.CreationRequest.builder()
                .flowId(UUID.randomUUID())
                .productId(new ProductId(UUID.randomUUID()))
                .collectionId(new CollectionId(UUID.randomUUID()))
                .revision(revision)
                .marketCode("A")
                .tradeType(TradeType.BUYING)
                .itemId(new ItemId(UUID.randomUUID()))
                .price(BigDecimal.TEN)
                .collectedAt(now)
                .validUntil(validUntil)
                .build();
    }

    @Test
    void rejectsInvalidReplacementRevisionAndPeriodBeforeWriting() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = replacementContext(factory, new MemoryMessageBus())) {
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            ReplacementMessageListener listener = context.getBean(ReplacementMessageListener.class);
            assertAll(
                    () ->
                            assertThrows(
                                    ConstraintViolationException.class,
                                    () ->
                                            listener.createReplacement(
                                                    replacementRequest(0, now.plusSeconds(60)))),
                    () ->
                            assertThrows(
                                    ConstraintViolationException.class,
                                    () ->
                                            listener.createReplacement(
                                                    replacementRequest(-1, now.plusSeconds(60)))),
                    () ->
                            assertThrows(
                                    InvalidPricePeriodException.class,
                                    () -> listener.createReplacement(replacementRequest(1, now))),
                    () ->
                            assertThrows(
                                    InvalidPricePeriodException.class,
                                    () ->
                                            listener.createReplacement(
                                                    replacementRequest(1, now.minusSeconds(1)))),
                    () ->
                            assertEquals(
                                    0,
                                    sql.queryForObject(
                                            "select count(*) from replacements", Integer.class)),
                    () ->
                            assertEquals(
                                    0,
                                    sql.queryForObject(
                                            "select count(*) from market_outbox", Integer.class)));
        }
    }

    @Test
    void rejectsMissingIdentifiersAndBlankFailureEntriesBeforeLookup() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = replacementContext(factory, new MemoryMessageBus())) {
            ReplacementApplicationService queries = context.getBean(ReplacementApplicationService.class);
            ReplacementMessageListener listener = context.getBean(ReplacementMessageListener.class);
            UUID saga = UUID.randomUUID();
            ReplacementId id = new ReplacementId(UUID.randomUUID());
            List<String> failures = java.util.Arrays.asList("사유", (String) null);
            ApprovalResponse approval =
                    ReplacementMessageListener.ApprovalResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .approved(false)
                            .failures(failures)
                            .build();
            UpdateResponse update =
                    ReplacementMessageListener.UpdateResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .updateId(null)
                            .status(UpdateStatus.FAILED)
                            .failures(failures)
                            .build();
            demo.common.messaging.MarketMessages.UpdateResponse marketMessage =
                    MarketMessages.UpdateResponse.builder()
                            .replacementId(id.value())
                            .updateId(null)
                            .status("FAILED")
                            .failures(failures)
                            .build();
            demo.common.messaging.CollectionMessages.ApprovalResponse collectionMessage =
                    CollectionMessages.ApprovalResponse.builder()
                            .replacementId(id.value())
                            .status("FAILED")
                            .cancellation(false)
                            .failures(failures)
                            .build();
            UpdateResponseMemoryListener market = context.getBean(UpdateResponseMemoryListener.class);
            CollectionApprovalResponseMemoryListener collection =
                    context.getBean(CollectionApprovalResponseMemoryListener.class);
            failures.set(1, "변경");
            for (String blank : List.of("", "  ")) {
                assertThrows(
                        ConstraintViolationException.class,
                        () ->
                                listener.onApprovalResponse(
                                        ReplacementMessageListener.ApprovalResponse.builder()
                                                .sagaId(saga)
                                                .replacementId(id)
                                                .approved(false)
                                                .failures(List.of("거절", blank))
                                                .build()));
                assertThrows(
                        ConstraintViolationException.class,
                        () ->
                                listener.onUpdateResponse(
                                        ReplacementMessageListener.UpdateResponse.builder()
                                                .sagaId(saga)
                                                .replacementId(id)
                                                .updateId(null)
                                                .status(UpdateStatus.FAILED)
                                                .failures(List.of(blank))
                                                .build()));
            }
            assertThrows(ConstraintViolationException.class, () -> market.receive(
                    new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), saga, marketMessage)));
            assertThrows(ConstraintViolationException.class, () -> collection.receive(
                    new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), saga, collectionMessage)));
            assertAll(
                    () ->
                            assertThrows(
                                    ConstraintViolationException.class,
                                    () -> queries.findById(null)),
                    () ->
                            assertThrows(
                                    ConstraintViolationException.class,
                                    () -> queries.findById(new ReplacementId(null))),
                    () ->
                            assertThrows(
                                    ConstraintViolationException.class,
                                    () -> listener.onApprovalResponse(approval)),
                    () ->
                            assertThrows(
                                    ConstraintViolationException.class,
                                    () -> listener.onUpdateResponse(update)),
                    () ->
                            assertThrows(
                                    ConstraintViolationException.class,
                                    () ->
                                            listener.onApprovalResponse(
                                                    ReplacementMessageListener.ApprovalResponse
                                                            .builder()
                                                            .sagaId(saga)
                                                            .replacementId(new ReplacementId(null))
                                                            .approved(true)
                                                            .failures(List.of())
                                                            .build())));
        }
    }

    @Test
    void replayMatchesEveryOriginalFieldEvenAfterTheSagaProgresses() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = replacementContext(factory, new MemoryMessageBus())) {
            ReplacementMessageListener listener = context.getBean(ReplacementMessageListener.class);
            ReplacementRepository repo = context.getBean(ReplacementRepository.class);
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            UUID flow = UUID.randomUUID();
            ProductId product = new ProductId(UUID.randomUUID());
            CollectionId collection = new CollectionId(UUID.randomUUID());
            ItemId item = new ItemId(UUID.randomUUID());
            Money price = new Money(BigDecimal.TEN);
            TradeType buy = TradeType.BUYING;
            Instant start = now.plusNanos(123);
            Instant end = start.plusSeconds(60);
            CreationRequest original =
                    CreationRequest.builder()
                            .flowId(flow)
                            .productId(product)
                            .collectionId(collection)
                            .revision(1)
                            .marketCode("A")
                            .tradeType(buy)
                            .itemId(item)
                            .price(price.amount())
                            .collectedAt(start)
                            .validUntil(end)
                            .build();
            listener.createReplacement(original);
            ReplacementId id = repo
                    .findByFlowId(flow)
                    .orElseThrow();
            UUID saga = sql.queryForObject("select saga_id from market_outbox", UUID.class);
            listener.onUpdateResponse(
                    ReplacementMessageListener.UpdateResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .updateId(UUID.randomUUID())
                            .status(UpdateStatus.COMPLETED)
                            .failures(List.of())
                            .build());
            listener.createReplacement(original);
            for (CreationRequest conflict :
                    List.of(
                            CreationRequest.builder()
                                    .flowId(flow)
                                    .productId(new ProductId(UUID.randomUUID()))
                                    .collectionId(collection)
                                    .revision(1)
                                    .marketCode("A")
                                    .tradeType(buy)
                                    .itemId(item)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CreationRequest.builder()
                                    .flowId(flow)
                                    .productId(product)
                                    .collectionId(new CollectionId(UUID.randomUUID()))
                                    .revision(1)
                                    .marketCode("A")
                                    .tradeType(buy)
                                    .itemId(item)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CreationRequest.builder()
                                    .flowId(flow)
                                    .productId(product)
                                    .collectionId(collection)
                                    .revision(2)
                                    .marketCode("A")
                                    .tradeType(buy)
                                    .itemId(item)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CreationRequest.builder()
                                    .flowId(flow)
                                    .productId(product)
                                    .collectionId(collection)
                                    .revision(1)
                                    .marketCode("B")
                                    .tradeType(buy)
                                    .itemId(item)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CreationRequest.builder()
                                    .flowId(flow)
                                    .productId(product)
                                    .collectionId(collection)
                                    .revision(1)
                                    .marketCode("A")
                                    .tradeType(TradeType.SELLING)
                                    .itemId(item)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CreationRequest.builder()
                                    .flowId(flow)
                                    .productId(product)
                                    .collectionId(collection)
                                    .revision(1)
                                    .marketCode("A")
                                    .tradeType(buy)
                                    .itemId(new ItemId(UUID.randomUUID()))
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CreationRequest.builder()
                                    .flowId(flow)
                                    .productId(product)
                                    .collectionId(collection)
                                    .revision(1)
                                    .marketCode("A")
                                    .tradeType(buy)
                                    .itemId(item)
                                    .price(BigDecimal.ONE)
                                    .collectedAt(start)
                                    .validUntil(end)
                                    .build(),
                            CreationRequest.builder()
                                    .flowId(flow)
                                    .productId(product)
                                    .collectionId(collection)
                                    .revision(1)
                                    .marketCode("A")
                                    .tradeType(buy)
                                    .itemId(item)
                                    .price(price.amount())
                                    .collectedAt(start.plusNanos(1))
                                    .validUntil(end)
                                    .build(),
                            CreationRequest.builder()
                                    .flowId(flow)
                                    .productId(product)
                                    .collectionId(collection)
                                    .revision(1)
                                    .marketCode("A")
                                    .tradeType(buy)
                                    .itemId(item)
                                    .price(price.amount())
                                    .collectedAt(start)
                                    .validUntil(end.plusNanos(1))
                                    .build())) {
                assertThrows(
                        ReplacementDomainException.class,
                        () -> listener.createReplacement(conflict),
                        conflict::toString);
            }
            assertEquals(id, repo.findByFlowId(flow).orElseThrow());
            assertEquals(ReplacementStatus.UPDATED, repo.getById(id).status());
            assertEquals(price, repo.getById(id).price());
            assertEquals(1, sql.queryForObject("select count(*) from replacements", Integer.class));
            assertEquals(
                    1, sql.queryForObject("select count(*) from market_outbox", Integer.class));
            assertEquals(
                    1, sql.queryForObject("select count(*) from collection_outbox", Integer.class));
        }
    }

    @Test
    void keepsSagaAndReplacementInStepAfterFailedApprovalRequest() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = replacementContext(factory, new MemoryMessageBus())) {
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            ReplacementMessageListener listener = context.getBean(ReplacementMessageListener.class);
            assertThrows(ConstraintViolationException.class, () -> listener.createReplacement(null));
            UUID flow = UUID.randomUUID();
            CreationRequest request =
                    ReplacementMessageListener.CreationRequest.builder()
                            .flowId(flow)
                            .productId(new ProductId(UUID.randomUUID()))
                            .collectionId(new CollectionId(UUID.randomUUID()))
                            .revision(1)
                            .marketCode("A")
                            .tradeType(TradeType.BUYING)
                            .itemId(new ItemId(UUID.randomUUID()))
                            .price(BigDecimal.TEN)
                            .collectedAt(now)
                            .validUntil(now.plusSeconds(60))
                            .build();
            CreationRequest invalid =
                    ReplacementMessageListener.CreationRequest.builder()
                            .flowId(flow)
                            .productId(request.productId())
                            .collectionId(request.collectionId())
                            .revision(1)
                            .marketCode("A")
                            .tradeType(TradeType.BUYING)
                            .itemId(request.itemId())
                            .price(BigDecimal.ZERO)
                            .collectedAt(now)
                            .validUntil(now.plusSeconds(60))
                            .build();
            assertThrows(ConstraintViolationException.class, () -> listener.createReplacement(invalid));
            CreationRequest unmarked =
                    ReplacementMessageListener.CreationRequest.builder()
                            .flowId(flow)
                            .productId(request.productId())
                            .collectionId(request.collectionId())
                            .revision(1)
                            .marketCode(" ")
                            .tradeType(TradeType.BUYING)
                            .itemId(request.itemId())
                            .price(request.price())
                            .collectedAt(request.collectedAt())
                            .validUntil(request.validUntil())
                            .build();
            assertThrows(ConstraintViolationException.class, () -> listener.createReplacement(unmarked));
            assertEquals(
                    0, sql.queryForObject("select count(*) from market_outbox", Integer.class));
            listener.createReplacement(request);
            listener.createReplacement(request);
            ReplacementRepository repo = context.getBean(ReplacementRepository.class);
            ReplacementId missing = new ReplacementId(UUID.randomUUID());
            assertTrue(repo.findById(missing).isEmpty());
            assertThrows(ReplacementNotFoundException.class, () -> repo.getById(missing));
            ReplacementId id = repo
                    .findByFlowId(flow)
                    .orElseThrow();
            UUID saga = sql.queryForObject("select saga_id from market_outbox", UUID.class);
            UpdateResponse result =
                    ReplacementMessageListener.UpdateResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .updateId(UUID.randomUUID())
                            .status(UpdateStatus.COMPLETED)
                            .failures(List.of())
                            .build();
            sql.execute("alter table collection_outbox add constraint stop_approval check (1 = 0)");
            assertThrows(DataIntegrityViolationException.class, () -> listener.onUpdateResponse(result));
            assertEquals(ReplacementStatus.PENDING, repo.findById(id).orElseThrow().status());
            assertEquals(
                    "STARTED",
                    sql.queryForObject("select saga_status from market_outbox", String.class));
            sql.execute("alter table collection_outbox drop constraint stop_approval");
            listener.onUpdateResponse(result);
            ApprovalResponse refusal =
                    ReplacementMessageListener.ApprovalResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .approved(false)
                            .failures(List.of("이미 변경됨"))
                            .build();
            listener.onApprovalResponse(refusal);
            listener.onApprovalResponse(refusal);
            assertEquals(ReplacementStatus.CANCELLING, repo.findById(id).orElseThrow().status());
            assertEquals(
                    2, sql.queryForObject("select count(*) from market_outbox", Integer.class));
            UpdateResponse cancelled =
                    ReplacementMessageListener.UpdateResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .updateId(result.updateId())
                            .status(UpdateStatus.CANCELLED)
                            .failures(List.of())
                            .build();
            listener.onUpdateResponse(cancelled);
            listener.onUpdateResponse(cancelled);
            assertEquals(ReplacementStatus.CANCELLED, repo.findById(id).orElseThrow().status());
            assertEquals(List.of("이미 변경됨"), repo.findById(id).orElseThrow().failureMessages());
            assertEquals(
                    2,
                    sql.queryForObject(
                            "select count(*) from market_outbox where saga_status='COMPENSATED'",
                            Integer.class));
            assertEquals(
                    "COMPENSATED",
                    sql.queryForObject("select saga_status from collection_outbox", String.class));
        }
    }

    @Test
    void recordsUnreadableMarketRequestWithoutAdvancingOrRetryingIt() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = replacementContext(factory, new MemoryMessageBus())) {
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            ReplacementMessageListener listener = context.getBean(ReplacementMessageListener.class);
            MarketOutboxScheduler publisher = context.getBean(MarketOutboxScheduler.class);
            MessageBus bus = context.getBean(MessageBus.class);
            CreationRequest first = replacementRequest(1, now.plusSeconds(60));
            listener.createReplacement(first);
            sql.update("update market_outbox set payload = ?", "{");

            assertThrows(IllegalStateException.class, publisher::processOutboxMessage);
            assertEquals(
                    "FAILED",
                    sql.queryForObject("select outbox_status from market_outbox", String.class));
            assertEquals(
                    "STARTED",
                    sql.queryForObject("select saga_status from market_outbox", String.class));
            assertTrue(bus.poll().isEmpty());

            CreationRequest next = replacementRequest(1, now.plusSeconds(60));
            listener.createReplacement(next);
            publisher.processOutboxMessage();
            assertEquals(next.flowId(), bus.poll().orElseThrow().flowId());
            assertTrue(bus.poll().isEmpty());
            assertEquals(
                    "FAILED",
                    sql.queryForObject(
                            "select outbox_status from market_outbox where flow_id = ?",
                            String.class,
                            first.flowId()));
        }
    }

    @Test
    void recordsFailedPublicationAndPropagatesTheQueueFailure() {
        MessageBus bus = mock(MessageBus.class);
        IllegalStateException failure = new IllegalStateException("시장 요청을 큐에 넣지 못했습니다.");
        doThrow(failure).when(bus).enqueue(any());
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = replacementContext(factory, bus)) {
            ReplacementMessageListener listener = context.getBean(ReplacementMessageListener.class);
            MarketOutboxScheduler publisher = context.getBean(MarketOutboxScheduler.class);
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            listener.createReplacement(replacementRequest(1, now.plusSeconds(60)));

            assertSame(failure, assertThrows(IllegalStateException.class, publisher::processOutboxMessage));
            assertEquals(
                    "FAILED",
                    sql.queryForObject("select outbox_status from market_outbox", String.class));
            assertEquals(
                    "STARTED",
                    sql.queryForObject("select saga_status from market_outbox", String.class));
        }
    }

    @Test
    void progressedSagaSuppressesLatePublicationAndRepeatedRepliesCreateOneConfirmation() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = replacementContext(factory, new MemoryMessageBus())) {
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            ReplacementMessageListener listener = context.getBean(ReplacementMessageListener.class);
            MarketOutboxScheduler publisher = context.getBean(MarketOutboxScheduler.class);
            MessageBus bus = context.getBean(MessageBus.class);
            CreationRequest request = replacementRequest(1, now.plusSeconds(60));
            listener.createReplacement(request);
            ReplacementId id =
                    context.getBean(ReplacementRepository.class)
                            .findByFlowId(request.flowId())
                            .orElseThrow();
            UUID saga = sql.queryForObject("select saga_id from market_outbox", UUID.class);
            UpdateResponse update =
                    ReplacementMessageListener.UpdateResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .updateId(UUID.randomUUID())
                            .status(UpdateStatus.COMPLETED)
                            .failures(List.of())
                            .build();

            // 시장 응답이 전송 완료 기록보다 먼저 도착했다.
            listener.onUpdateResponse(update);
            listener.onUpdateResponse(update);
            assertEquals(
                    "STARTED",
                    sql.queryForObject("select outbox_status from market_outbox", String.class));
            assertEquals(
                    1, sql.queryForObject("select count(*) from collection_outbox", Integer.class));
            publisher.processOutboxMessage();
            assertTrue(bus.poll().isEmpty());

            ApprovalResponse approval =
                    ReplacementMessageListener.ApprovalResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .approved(true)
                            .failures(List.of())
                            .build();
            listener.onApprovalResponse(approval);
            listener.onApprovalResponse(approval);
            assertEquals(
                    2, sql.queryForObject("select count(*) from market_outbox", Integer.class));
            publisher.processOutboxMessage();
            assertTrue(bus.poll().isPresent());
            assertTrue(bus.poll().isEmpty());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rollsBackBothSagasWhenConfirmationOrCancellationCannotBeStored(boolean approved) {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = replacementContext(factory, new MemoryMessageBus())) {
            JdbcTemplate sql = new JdbcTemplate(context.getBean(DataSource.class));
            ReplacementMessageListener listener = context.getBean(ReplacementMessageListener.class);
            ReplacementRepository repo = context.getBean(ReplacementRepository.class);
            CreationRequest request = replacementRequest(1, now.plusSeconds(60));
            listener.createReplacement(request);
            ReplacementId id = repo
                    .findByFlowId(request.flowId())
                    .orElseThrow();
            UUID saga = sql.queryForObject("select saga_id from market_outbox", UUID.class);
            listener.onUpdateResponse(
                    ReplacementMessageListener.UpdateResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .updateId(UUID.randomUUID())
                            .status(UpdateStatus.COMPLETED)
                            .failures(List.of())
                            .build());
            ApprovalResponse reply =
                    ReplacementMessageListener.ApprovalResponse.builder()
                            .sagaId(saga)
                            .replacementId(id)
                            .approved(approved)
                            .failures(approved ? List.of() : List.of("식별 변경"))
                            .build();
            String market =
                    "select message_id, update_id, saga_status, outbox_status from market_outbox";
            String collection =
                    "select message_id, saga_status, outbox_status from collection_outbox";
            Map<String, Object> originalMarket = sql.queryForMap(market);
            Map<String, Object> originalCollection = sql.queryForMap(collection);

            sql.execute(
                    "alter table market_outbox add constraint stop_next check (type = 'UPDATE')");
            assertThrows(DataIntegrityViolationException.class, () -> listener.onApprovalResponse(reply));
            assertEquals(ReplacementStatus.UPDATED, repo.getById(id).status());
            assertTrue(repo.getById(id).failureMessages().isEmpty());
            assertEquals(originalMarket, sql.queryForMap(market));
            assertEquals(originalCollection, sql.queryForMap(collection));

            sql.execute("alter table market_outbox drop constraint stop_next");
            listener.onApprovalResponse(reply);
            assertEquals(
                    approved ? ReplacementStatus.APPROVED : ReplacementStatus.CANCELLING,
                    repo.getById(id).status());
            assertEquals(
                    approved ? "UPDATE_CONFIRM" : "UPDATE_CANCELLATION",
                    sql.queryForObject(
                            "select type from market_outbox where type <> 'UPDATE'", String.class));
        }
    }
}
