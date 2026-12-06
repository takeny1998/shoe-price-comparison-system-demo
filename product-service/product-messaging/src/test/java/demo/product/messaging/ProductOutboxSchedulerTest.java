package demo.product.messaging;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.messaging.MessageEnvelope;
import demo.product.application.ProductApprovalRequestHelper;
import demo.product.application.ProductProfitCalculationRequestHelper;
import demo.product.application.outbox.scheduler.ProductOutboxScheduler;
import demo.product.application.ports.input.message.listener.ProductMessageListener.ApprovalRequest;
import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import demo.product.dataaccess.adapter.IntegrationApprovalRepositoryImpl;
import demo.product.dataaccess.adapter.IntegrationOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.MemberOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.ObservationRepositoryImpl;
import demo.product.dataaccess.adapter.ProductMemoryTransaction;
import demo.product.dataaccess.adapter.ProductOutboxDispatchRepositoryImpl;
import demo.product.dataaccess.adapter.ProductRepositoryImpl;
import demo.product.domain.ProductDomainServiceImpl;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ProductOutboxSchedulerTest {
    @Test
    void failedPublishAndRepeatedRequestsKeepTheOriginalEnvelope() {
        final ProductMemoryTransaction transaction = new ProductMemoryTransaction();
        final ProductRepositoryImpl products = new ProductRepositoryImpl(transaction);
        final ObservationRepositoryImpl observations = new ObservationRepositoryImpl(transaction);
        final IntegrationApprovalRepositoryImpl approvals = new IntegrationApprovalRepositoryImpl(transaction);
        final IntegrationOutboxRepositoryImpl productIntegrationOutbox = new IntegrationOutboxRepositoryImpl(transaction);
        final MemberOutboxRepositoryImpl productMemberOutbox = new MemberOutboxRepositoryImpl(transaction);
        final ProductOutboxDispatchRepositoryImpl productDispatch = new ProductOutboxDispatchRepositoryImpl(transaction);
        final ProductDomainServiceImpl domain = new ProductDomainServiceImpl(Clock.systemUTC());
        final ProductApprovalRequestHelper approval = new ProductApprovalRequestHelper(products, observations, approvals, domain, productIntegrationOutbox, transaction);
        final ProductProfitCalculationRequestHelper profit = new ProductProfitCalculationRequestHelper(observations, domain, productMemberOutbox, transaction);
        final ApprovalRequest approvalRequest = new ApprovalRequest(UUID.randomUUID(), UUID.randomUUID(),
                new IntegrationId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), 1);
        final Money amount = new Money(BigDecimal.TEN);
        final ProfitCalculationRequest quote = new ProfitCalculationRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new MemberId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), amount, amount,
                0);
        approval.acceptIntegration(approvalRequest);
        profit.calculateProfit(quote, MembershipGrade.LEVEL_0);
        final List<Transmission> original = productDispatch.pending();

        final ProductOutboxScheduler failing = publisher(productDispatch, envelope -> {
            throw new IllegalStateException("모의 전송 실패");
        });
        assertThrows(IllegalStateException.class, failing::publishPending);
        assertEquals(original, productDispatch.pending());

        final List<MessageEnvelope<?>> sent = new ArrayList<>();
        final ProductOutboxScheduler publisher = publisher(productDispatch, sent::add);
        publisher.publishPending();
        final List<MessageEnvelope<?>> first = List.copyOf(sent);
        assertEquals(2, first.size());
        assertEquals(approvalRequest.sagaId(), first.getFirst().sagaId());
        assertEquals(quote.flowId(), first.getLast().flowId());

        productIntegrationOutbox.findApprovalResponse(approvalRequest.sagaId(), false).orElseThrow();
        productMemberOutbox.findProfitResponse(quote.sagaId()).orElseThrow();
        assertTrue(productDispatch.pending().isEmpty());
        approval.acceptIntegration(approvalRequest);
        profit.calculateProfit(quote, MembershipGrade.LEVEL_0);
        publisher.publishPending();
        assertEquals(first, sent.subList(2, 4));
        assertTrue(productDispatch.pending().isEmpty());
    }

    private ProductOutboxScheduler publisher(final ProductOutboxDispatchRepository repository, final Consumer<MessageEnvelope<?>> transport) {
        return new ProductOutboxScheduler(repository, new IntegrationRequestMemoryPublisher(transport),
                new ProductApprovalResponseMemoryPublisher(transport), new ProductProfitCalculationResponseMemoryPublisher(transport));
    }
}
