package demo.product.messaging;

import demo.common.domain.IntegrationId;
import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.messaging.MessageEnvelope;
import demo.product.application.ProductApprovalRequestHelper;
import demo.product.application.ProductProfitCalculationRequestHelper;
import demo.product.application.ports.input.ProductMessageListener.ApprovalRequest;
import demo.product.application.ports.input.ProductMessageListener.ProfitCalculationRequest;
import demo.product.application.ports.output.ProductOutbox.Transmission;
import demo.product.dataaccess.MemoryIntegrationApprovalRepository;
import demo.product.dataaccess.MemoryObservationRepository;
import demo.product.dataaccess.MemoryProductOutbox;
import demo.product.dataaccess.MemoryProductRepository;
import demo.product.domain.ProductDomainServiceImpl;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ProductOutboundAdapterTest {
    @Test
    void failedPublishAndRepeatedRequestsKeepTheOriginalEnvelope() {
        final MemoryObservationRepository observations = new MemoryObservationRepository();
        final MemoryProductOutbox outbox = new MemoryProductOutbox();
        final ProductDomainServiceImpl domain = new ProductDomainServiceImpl(Clock.systemUTC());
        final ProductApprovalRequestHelper approval = new ProductApprovalRequestHelper(new MemoryProductRepository(), observations,
                new MemoryIntegrationApprovalRepository(), domain, outbox);
        final ProductProfitCalculationRequestHelper profit = new ProductProfitCalculationRequestHelper(observations, domain, outbox);
        final ApprovalRequest approvalRequest = new ApprovalRequest(UUID.randomUUID(), UUID.randomUUID(),
                new IntegrationId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), 1);
        final Money amount = new Money(BigDecimal.TEN);
        final ProfitCalculationRequest quote = new ProfitCalculationRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new MemberId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), amount, amount,
                0);
        approval.acceptIntegration(approvalRequest);
        profit.calculateProfit(quote, MembershipGrade.LEVEL_0);
        final List<Transmission> original = outbox.pending();

        final ProductOutboundAdapter failing = new ProductOutboundAdapter(outbox, envelope -> {
            throw new IllegalStateException("모의 전송 실패");
        });
        assertThrows(IllegalStateException.class, failing::publishPending);
        assertEquals(original, outbox.pending());

        final List<MessageEnvelope<?>> sent = new ArrayList<>();
        final ProductOutboundAdapter publisher = new ProductOutboundAdapter(outbox, sent::add);
        publisher.publishPending();
        final List<MessageEnvelope<?>> first = List.copyOf(sent);
        assertEquals(2, first.size());
        assertEquals(approvalRequest.sagaId(), first.getFirst().sagaId());
        assertEquals(quote.flowId(), first.getLast().flowId());

        outbox.findApprovalResponse(approvalRequest.sagaId(), false).orElseThrow();
        outbox.findProfitResponse(quote.sagaId()).orElseThrow();
        assertTrue(outbox.pending().isEmpty());
        approval.acceptIntegration(approvalRequest);
        profit.calculateProfit(quote, MembershipGrade.LEVEL_0);
        publisher.publishPending();
        assertEquals(first, sent.subList(2, 4));
        assertTrue(outbox.pending().isEmpty());
    }
}
