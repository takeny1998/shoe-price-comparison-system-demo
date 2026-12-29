package demo.replacement.container;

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
import demo.replacement.application.ports.input.service.ReplacementApplicationService;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.CreationRequest;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.replacement.domain.exception.ReplacementNotFoundException;
import demo.replacement.domain.valueobject.ReplacementStatus;
import demo.replacement.messaging.listener.memory.CollectionApprovalResponseMemoryListener;
import demo.replacement.messaging.listener.memory.UpdateResponseMemoryListener;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class ReplacementConfigurationTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    private AnnotationConfigApplicationContext replacementContext(ValidatorFactory factory, MessageBus bus) {
        var context = new AnnotationConfigApplicationContext();
        context.registerBean(Clock.class, () -> clock);
        context.registerBean(MessageBus.class, () -> bus);
        context.registerBean(ValidatorFactory.class, () -> factory);
        context.registerBean(Validator.class, () -> factory.getValidator());
        context.register(ReplacementConfiguration.class);
        context.refresh();
        return context;
    }

    private ReplacementMessageListener.CreationRequest replacementRequest(long revision, Instant validUntil) {
        return new ReplacementMessageListener.CreationRequest(UUID.randomUUID(),
                new ProductId(UUID.randomUUID()), new CollectionId(UUID.randomUUID()), revision,
                "A", TradeType.BUYING, new ItemId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), now, validUntil);
    }

    @Test
    void rejectsInvalidReplacementRevisionAndPeriodBeforeWriting() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = replacementContext(factory, new MemoryMessageBus())) {
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var listener = context.getBean(ReplacementMessageListener.class);
            assertAll(
                    () -> assertThrows(ConstraintViolationException.class,
                            () -> listener.createReplacement(replacementRequest(0, now.plusSeconds(60)))),
                    () -> assertThrows(ConstraintViolationException.class,
                            () -> listener.createReplacement(replacementRequest(-1, now.plusSeconds(60)))),
                    () -> assertThrows(ConstraintViolationException.class,
                            () -> listener.createReplacement(replacementRequest(1, now))),
                    () -> assertThrows(ConstraintViolationException.class,
                            () -> listener.createReplacement(replacementRequest(1, now.minusSeconds(1)))),
                    () -> assertEquals(0, sql.queryForObject("select count(*) from replacements", Integer.class)),
                    () -> assertEquals(0, sql.queryForObject("select count(*) from market_outbox", Integer.class)));
        }
    }

    @Test
    void rejectsMissingIdentifierValuesAndNullFailureEntriesBeforeLookup() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = replacementContext(factory, new MemoryMessageBus())) {
            var queries = context.getBean(ReplacementApplicationService.class);
            var listener = context.getBean(ReplacementMessageListener.class);
            var saga = UUID.randomUUID();
            var id = new ReplacementId(UUID.randomUUID());
            var failures = java.util.Arrays.asList("사유", (String) null);
            var approval = new ReplacementMessageListener.ApprovalResponse(saga, id, false, failures);
            var update = new ReplacementMessageListener.UpdateResponse(saga, id, null, UpdateStatus.FAILED, failures);
            var marketMessage = new MarketMessages.UpdateResponse(id.value(), null, "FAILED", failures);
            var collectionMessage = new CollectionMessages.ApprovalResponse(id.value(), "FAILED", false, failures);
            var market = context.getBean(UpdateResponseMemoryListener.class);
            var collection = context.getBean(CollectionApprovalResponseMemoryListener.class);
            failures.set(1, "변경");
            assertThrows(ConstraintViolationException.class, () -> market.receive(
                    new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), saga, marketMessage)));
            assertThrows(ConstraintViolationException.class, () -> collection.receive(
                    new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), saga, collectionMessage)));
            assertAll(
                    () -> assertThrows(ConstraintViolationException.class, () -> queries.findById(null)),
                    () -> assertThrows(ConstraintViolationException.class, () -> queries.findById(new ReplacementId(null))),
                    () -> assertThrows(ConstraintViolationException.class, () -> listener.onApprovalResponse(approval)),
                    () -> assertThrows(ConstraintViolationException.class, () -> listener.onUpdateResponse(update)),
                    () -> assertThrows(ConstraintViolationException.class, () -> listener.onApprovalResponse(
                            new ReplacementMessageListener.ApprovalResponse(saga, new ReplacementId(null), true, List.of()))));
        }
    }

    @Test
    void replayMatchesEveryOriginalFieldEvenAfterTheSagaProgresses() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = replacementContext(factory, new MemoryMessageBus())) {
            var listener = context.getBean(ReplacementMessageListener.class);
            var repo = context.getBean(ReplacementRepository.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var flow = UUID.randomUUID();
            var product = new ProductId(UUID.randomUUID());
            var collection = new CollectionId(UUID.randomUUID());
            var item = new ItemId(UUID.randomUUID());
            var price = new Money(BigDecimal.TEN);
            var buy = TradeType.BUYING;
            var start = now.plusNanos(123);
            var end = start.plusSeconds(60);
            var original = new CreationRequest(flow, product, collection, 1, "A", buy, item, price, start, end);
            listener.createReplacement(original);
            var id = repo.findByFlowId(flow).orElseThrow();
            var saga = sql.queryForObject("select saga_id from market_outbox", UUID.class);
            listener.onUpdateResponse(new ReplacementMessageListener.UpdateResponse(
                    saga, id, UUID.randomUUID(), UpdateStatus.COMPLETED, List.of()));
            listener.createReplacement(original);
            for (var conflict : List.of(
                    new CreationRequest(flow, new ProductId(UUID.randomUUID()), collection, 1, "A", buy, item, price, start, end),
                    new CreationRequest(flow, product, new CollectionId(UUID.randomUUID()), 1, "A", buy, item, price, start, end),
                    new CreationRequest(flow, product, collection, 2, "A", buy, item, price, start, end),
                    new CreationRequest(flow, product, collection, 1, "B", buy, item, price, start, end),
                    new CreationRequest(flow, product, collection, 1, "A", TradeType.SELLING, item, price, start, end),
                    new CreationRequest(flow, product, collection, 1, "A", buy, new ItemId(UUID.randomUUID()), price, start, end),
                    new CreationRequest(flow, product, collection, 1, "A", buy, item, new Money(BigDecimal.ONE), start, end),
                    new CreationRequest(flow, product, collection, 1, "A", buy, item, price, start.plusNanos(1), end),
                    new CreationRequest(flow, product, collection, 1, "A", buy, item, price, start, end.plusNanos(1)))) {
                assertThrows(ReplacementDomainException.class, () -> listener.createReplacement(conflict), conflict::toString);
            }
            assertEquals(id, repo.findByFlowId(flow).orElseThrow());
            assertEquals(ReplacementStatus.UPDATED, repo.getById(id).status());
            assertEquals(price, repo.getById(id).price());
            assertEquals(1, sql.queryForObject("select count(*) from replacements", Integer.class));
            assertEquals(1, sql.queryForObject("select count(*) from market_outbox", Integer.class));
            assertEquals(1, sql.queryForObject("select count(*) from collection_outbox", Integer.class));
        }
    }

    @Test
    void keepsSagaAndReplacementInStepAfterFailedApprovalRequest() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = replacementContext(factory, new MemoryMessageBus())) {
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var listener = context.getBean(ReplacementMessageListener.class);
            assertThrows(ConstraintViolationException.class, () -> listener.createReplacement(null));
            var flow = UUID.randomUUID();
            var request = new ReplacementMessageListener.CreationRequest(flow, new ProductId(UUID.randomUUID()),
                    new CollectionId(UUID.randomUUID()), 1, "A", TradeType.BUYING, new ItemId(UUID.randomUUID()),
                    new Money(BigDecimal.TEN), now, now.plusSeconds(60));
            var invalid = new ReplacementMessageListener.CreationRequest(flow, request.productId(),
                    request.collectionId(), 1, "A", TradeType.BUYING, request.itemId(),
                    new Money(BigDecimal.ZERO), now, now.plusSeconds(60));
            assertThrows(ConstraintViolationException.class, () -> listener.createReplacement(invalid));
            var unmarked = new ReplacementMessageListener.CreationRequest(flow, request.productId(),
                    request.collectionId(), 1, " ", TradeType.BUYING, request.itemId(),
                    request.price(), request.collectedAt(), request.validUntil());
            assertThrows(ConstraintViolationException.class, () -> listener.createReplacement(unmarked));
            assertEquals(0, sql.queryForObject("select count(*) from market_outbox", Integer.class));
            listener.createReplacement(request);
            listener.createReplacement(request);
            var repo = context.getBean(ReplacementRepository.class);
            var missing = new ReplacementId(UUID.randomUUID());
            assertTrue(repo.findById(missing).isEmpty());
            assertThrows(ReplacementNotFoundException.class, () -> repo.getById(missing));
            var id = repo.findByFlowId(flow).orElseThrow();
            var saga = sql.queryForObject("select saga_id from market_outbox", UUID.class);
            var result = new ReplacementMessageListener.UpdateResponse(saga, id, UUID.randomUUID(),
                    UpdateStatus.COMPLETED, List.of());
            sql.execute("alter table collection_outbox add constraint stop_approval check (1 = 0)");
            assertThrows(DataIntegrityViolationException.class, () -> listener.onUpdateResponse(result));
            assertEquals(ReplacementStatus.PENDING, repo.findById(id).orElseThrow().status());
            assertEquals("STARTED", sql.queryForObject("select saga_status from market_outbox", String.class));
            sql.execute("alter table collection_outbox drop constraint stop_approval");
            listener.onUpdateResponse(result);
            var refusal = new ReplacementMessageListener.ApprovalResponse(saga, id,
                    false, List.of("이미 변경됨"));
            listener.onApprovalResponse(refusal);
            listener.onApprovalResponse(refusal);
            assertEquals(ReplacementStatus.CANCELLING, repo.findById(id).orElseThrow().status());
            assertEquals(2, sql.queryForObject("select count(*) from market_outbox", Integer.class));
            var cancelled = new ReplacementMessageListener.UpdateResponse(saga, id, result.updateId(),
                    UpdateStatus.CANCELLED, List.of());
            listener.onUpdateResponse(cancelled);
            listener.onUpdateResponse(cancelled);
            assertEquals(ReplacementStatus.CANCELLED, repo.findById(id).orElseThrow().status());
            assertEquals(List.of("이미 변경됨"), repo.findById(id).orElseThrow().failureMessages());
            assertEquals(2, sql.queryForObject(
                    "select count(*) from market_outbox where saga_status='COMPENSATED'", Integer.class));
            assertEquals("COMPENSATED", sql.queryForObject("select saga_status from collection_outbox", String.class));
        }
    }

    @Test
    void recordsUnreadableMarketRequestWithoutAdvancingOrRetryingIt() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = replacementContext(factory, new MemoryMessageBus())) {
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var listener = context.getBean(ReplacementMessageListener.class);
            var publisher = context.getBean(MarketOutboxScheduler.class);
            var bus = context.getBean(MessageBus.class);
            var first = replacementRequest(1, now.plusSeconds(60));
            listener.createReplacement(first);
            sql.update("update market_outbox set payload = ?", "{");

            assertThrows(IllegalStateException.class, publisher::processOutboxMessage);
            assertEquals("FAILED", sql.queryForObject("select outbox_status from market_outbox", String.class));
            assertEquals("STARTED", sql.queryForObject("select saga_status from market_outbox", String.class));
            assertTrue(bus.poll().isEmpty());

            var next = replacementRequest(1, now.plusSeconds(60));
            listener.createReplacement(next);
            publisher.processOutboxMessage();
            assertEquals(next.flowId(), bus.poll().orElseThrow().flowId());
            assertTrue(bus.poll().isEmpty());
            assertEquals("FAILED", sql.queryForObject(
                    "select outbox_status from market_outbox where flow_id = ?", String.class, first.flowId()));
        }
    }

    @Test
    void recordsFailedPublicationAndPropagatesTheQueueFailure() {
        var bus = mock(MessageBus.class);
        var failure = new IllegalStateException("시장 요청을 큐에 넣지 못했습니다.");
        doThrow(failure).when(bus).enqueue(any());
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = replacementContext(factory, bus)) {
            var listener = context.getBean(ReplacementMessageListener.class);
            var publisher = context.getBean(MarketOutboxScheduler.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            listener.createReplacement(replacementRequest(1, now.plusSeconds(60)));

            assertSame(failure, assertThrows(IllegalStateException.class, publisher::processOutboxMessage));
            assertEquals("FAILED", sql.queryForObject("select outbox_status from market_outbox", String.class));
            assertEquals("STARTED", sql.queryForObject("select saga_status from market_outbox", String.class));
        }
    }

    @Test
    void progressedSagaSuppressesLatePublicationAndRepeatedRepliesCreateOneConfirmation() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = replacementContext(factory, new MemoryMessageBus())) {
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var listener = context.getBean(ReplacementMessageListener.class);
            var publisher = context.getBean(MarketOutboxScheduler.class);
            var bus = context.getBean(MessageBus.class);
            var request = replacementRequest(1, now.plusSeconds(60));
            listener.createReplacement(request);
            var id = context.getBean(ReplacementRepository.class).findByFlowId(request.flowId()).orElseThrow();
            var saga = sql.queryForObject("select saga_id from market_outbox", UUID.class);
            var update = new ReplacementMessageListener.UpdateResponse(saga, id, UUID.randomUUID(),
                    UpdateStatus.COMPLETED, List.of());

            // 시장 응답이 전송 완료 기록보다 먼저 도착했다.
            listener.onUpdateResponse(update);
            listener.onUpdateResponse(update);
            assertEquals("STARTED", sql.queryForObject("select outbox_status from market_outbox", String.class));
            assertEquals(1, sql.queryForObject("select count(*) from collection_outbox", Integer.class));
            publisher.processOutboxMessage();
            assertTrue(bus.poll().isEmpty());

            var approval = new ReplacementMessageListener.ApprovalResponse(saga, id, true, List.of());
            listener.onApprovalResponse(approval);
            listener.onApprovalResponse(approval);
            assertEquals(2, sql.queryForObject("select count(*) from market_outbox", Integer.class));
            publisher.processOutboxMessage();
            assertTrue(bus.poll().isPresent());
            assertTrue(bus.poll().isEmpty());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rollsBackBothSagasWhenConfirmationOrCancellationCannotBeStored(boolean approved) {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             var context = replacementContext(factory, new MemoryMessageBus())) {
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var listener = context.getBean(ReplacementMessageListener.class);
            var repo = context.getBean(ReplacementRepository.class);
            var request = replacementRequest(1, now.plusSeconds(60));
            listener.createReplacement(request);
            var id = repo.findByFlowId(request.flowId()).orElseThrow();
            var saga = sql.queryForObject("select saga_id from market_outbox", UUID.class);
            listener.onUpdateResponse(new ReplacementMessageListener.UpdateResponse(
                    saga, id, UUID.randomUUID(), UpdateStatus.COMPLETED, List.of()));
            var reply = new ReplacementMessageListener.ApprovalResponse(
                    saga, id, approved, approved ? List.of() : List.of("식별 변경"));
            String market = "select message_id, update_id, saga_status, outbox_status from market_outbox";
            String collection = "select message_id, saga_status, outbox_status from collection_outbox";
            var originalMarket = sql.queryForMap(market);
            var originalCollection = sql.queryForMap(collection);

            sql.execute("alter table market_outbox add constraint stop_next check (type = 'UPDATE')");
            assertThrows(DataIntegrityViolationException.class, () -> listener.onApprovalResponse(reply));
            assertEquals(ReplacementStatus.UPDATED, repo.getById(id).status());
            assertTrue(repo.getById(id).failureMessages().isEmpty());
            assertEquals(originalMarket, sql.queryForMap(market));
            assertEquals(originalCollection, sql.queryForMap(collection));

            sql.execute("alter table market_outbox drop constraint stop_next");
            listener.onApprovalResponse(reply);
            assertEquals(approved ? ReplacementStatus.APPROVED : ReplacementStatus.CANCELLING, repo.getById(id).status());
            assertEquals(approved ? "UPDATE_CONFIRM" : "UPDATE_CANCELLATION",
                    sql.queryForObject("select type from market_outbox where type <> 'UPDATE'", String.class));
        }
    }
}
