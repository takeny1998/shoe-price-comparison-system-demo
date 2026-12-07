package demo.product.messaging;

import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.messaging.MessageEnvelope;
import demo.outbox.OutboxStatus;
import demo.product.application.ProductApprovalRequestHelper;
import demo.product.application.ProductProfitCalculationRequestHelper;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.Type;
import demo.product.application.outbox.model.member.MemberOutboxMessage;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.scheduler.integration.IntegrationOutboxScheduler;
import demo.product.application.outbox.scheduler.member.MemberOutboxScheduler;
import demo.product.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.product.application.outbox.scheduler.member.MemberOutboxHelper;
import demo.product.application.ports.input.message.listener.ProductMessageListener.ApprovalRequest;
import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;
import demo.product.dataaccess.adapter.IntegrationApprovalRepositoryImpl;
import demo.product.dataaccess.adapter.IntegrationOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.MemberOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.ObservationRepositoryImpl;
import demo.product.dataaccess.adapter.ProductMemoryTransaction;
import demo.product.dataaccess.adapter.ProductRepositoryImpl;
import demo.product.dataaccess.mapper.IntegrationApprovalDataAccessMapper;
import demo.product.dataaccess.mapper.IntegrationOutboxDataAccessMapper;
import demo.product.dataaccess.mapper.MemberOutboxDataAccessMapper;
import demo.product.dataaccess.mapper.ObservationDataAccessMapper;
import demo.product.dataaccess.mapper.ProductDataAccessMapper;
import demo.product.domain.ProductDomainServiceImpl;
import demo.product.messaging.mapper.ProductMessagingDataMapper;
import demo.product.messaging.publisher.memory.IntegrationRequestMemoryPublisher;
import demo.product.messaging.publisher.memory.ProductApprovalResponseMemoryPublisher;
import demo.product.messaging.publisher.memory.ProductProfitCalculationResponseMemoryPublisher;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ProductOutboxSchedulerTest {
    @Test
    void failedPublishAndRepeatedRequestsKeepTheOriginalEnvelope() {
        final ProductMemoryTransaction transaction = new ProductMemoryTransaction();
        final ProductRepositoryImpl products = new ProductRepositoryImpl(transaction, new ProductDataAccessMapper());
        final ObservationRepositoryImpl observations = new ObservationRepositoryImpl(transaction, new ObservationDataAccessMapper());
        final IntegrationApprovalRepositoryImpl approvals = new IntegrationApprovalRepositoryImpl(transaction, new IntegrationApprovalDataAccessMapper());
        final IntegrationOutboxRepositoryImpl productIntegrationOutbox = new IntegrationOutboxRepositoryImpl(transaction, new IntegrationOutboxDataAccessMapper());
        final MemberOutboxRepositoryImpl productMemberOutbox = new MemberOutboxRepositoryImpl(transaction, new MemberOutboxDataAccessMapper());
        final ProductDomainServiceImpl domain = new ProductDomainServiceImpl(Clock.systemUTC());
        final ProductApprovalRequestHelper approval = new ProductApprovalRequestHelper(products, observations, approvals, domain, new IntegrationOutboxHelper(productIntegrationOutbox), transaction, new ProductDataMapper());
        final ProductProfitCalculationRequestHelper profit = new ProductProfitCalculationRequestHelper(observations, domain, new MemberOutboxHelper(productMemberOutbox), transaction, new ProductDataMapper());
        final ApprovalRequest approvalRequest = new ApprovalRequest(UUID.randomUUID(), UUID.randomUUID(),
                new IntegrationId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), 1);
        final Money amount = new Money(BigDecimal.TEN);
        final ProfitCalculationRequest quote = new ProfitCalculationRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new MemberId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), amount, amount,
                0);
        approval.acceptIntegration(approvalRequest);
        profit.calculateProfit(quote, MembershipGrade.LEVEL_0);
        final List<IntegrationOutboxMessage<?>> original = productIntegrationOutbox.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED);
        final List<MemberOutboxMessage> originalProfits = productMemberOutbox.findByStatus(OutboxStatus.STARTED);
        assertEquals(1, original.size());
        assertEquals(1, originalProfits.size());
        assertTrue(productIntegrationOutbox.findByTypeAndStatus(Type.OBSERVATION_FLOW_NAME, OutboxStatus.STARTED).isEmpty());

        final Runnable failing = publisher(productIntegrationOutbox, productMemberOutbox, envelope -> {
            throw new IllegalStateException("모의 전송 실패");
        });
        failing.run();
        assertTrue(productIntegrationOutbox.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED).isEmpty());
        assertEquals(original, productIntegrationOutbox.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.FAILED));
        assertEquals(originalProfits, productMemberOutbox.findByStatus(OutboxStatus.FAILED));

        final List<MessageEnvelope<?>> sent = new ArrayList<>();
        final Runnable publisher = publisher(productIntegrationOutbox, productMemberOutbox, sent::add);
        publisher.run();
        assertTrue(sent.isEmpty());
        approval.acceptIntegration(approvalRequest);
        profit.calculateProfit(quote, MembershipGrade.LEVEL_0);
        assertEquals(original, productIntegrationOutbox.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED));
        assertEquals(originalProfits, productMemberOutbox.findByStatus(OutboxStatus.STARTED));
        publisher.run();
        final List<MessageEnvelope<?>> first = List.copyOf(sent);
        assertEquals(2, first.size());
        assertEquals(approvalRequest.sagaId(), first.getFirst().sagaId());
        assertEquals(quote.flowId(), first.getLast().flowId());

        productIntegrationOutbox.findApprovalResponse(approvalRequest.sagaId(), false).orElseThrow();
        productMemberOutbox.findProfitResponse(quote.sagaId()).orElseThrow();
        assertTrue(productIntegrationOutbox.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED).isEmpty());
        approval.acceptIntegration(approvalRequest);
        profit.calculateProfit(quote, MembershipGrade.LEVEL_0);
        publisher.run();
        assertEquals(first, sent.subList(2, 4));
        assertTrue(productIntegrationOutbox.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED).isEmpty());
    }

    @Test
    void outboxStaysStartedUntilThePublisherCallsBack() {
        final ProductMemoryTransaction transaction = new ProductMemoryTransaction();
        final IntegrationOutboxRepositoryImpl approvals = new IntegrationOutboxRepositoryImpl(transaction, new IntegrationOutboxDataAccessMapper());
        final ApprovalResponse approval = new ApprovalResponse(UUID.randomUUID(), UUID.randomUUID(),
                new IntegrationId(UUID.randomUUID()), IntegrationApprovalStatus.APPROVED, false, List.of());
        new IntegrationOutboxHelper(approvals).saveResponseOutboxMessage(approval);
        final IntegrationOutboxMessage<?> original = approvals.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED).getFirst();
        final List<Runnable> completions = new ArrayList<>();
        final IntegrationOutboxScheduler scheduler = new IntegrationOutboxScheduler(new IntegrationOutboxHelper(approvals),
                (message, callback) -> { throw new AssertionError("통합 요청을 발행해서는 안 됩니다."); },
                (message, callback) -> completions.add(() -> callback.accept(message, OutboxStatus.COMPLETED)));
        scheduler.processOutboxMessage();

        assertEquals(List.of(original), approvals.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED));
        assertTrue(approvals.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.COMPLETED).isEmpty());
        completions.getFirst().run();
        assertTrue(approvals.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED).isEmpty());
        assertEquals(List.of(original), approvals.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.COMPLETED));
    }

    private Runnable publisher(final IntegrationOutboxRepositoryImpl approvals,
                               final MemberOutboxRepositoryImpl profits, final Consumer<MessageEnvelope<?>> transport) {
        final IntegrationOutboxScheduler integration = new IntegrationOutboxScheduler(new IntegrationOutboxHelper(approvals),
                new IntegrationRequestMemoryPublisher(transport, new ProductMessagingDataMapper()), new ProductApprovalResponseMemoryPublisher(transport, new ProductMessagingDataMapper()));
        final MemberOutboxScheduler member = new MemberOutboxScheduler(new MemberOutboxHelper(profits),
                new ProductProfitCalculationResponseMemoryPublisher(transport, new ProductMessagingDataMapper()));
        return () -> {
            integration.processOutboxMessage();
            member.processOutboxMessage();
        };
    }
}
