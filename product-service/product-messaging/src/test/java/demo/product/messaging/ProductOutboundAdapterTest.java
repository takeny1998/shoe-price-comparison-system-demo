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
        final var observations = new MemoryObservationRepository();
        final var outbox = new MemoryProductOutbox();
        final var domain = new ProductDomainServiceImpl(Clock.systemUTC());
        final var approval = new ProductApprovalRequestHelper(new MemoryProductRepository(), observations,
                new MemoryIntegrationApprovalRepository(), domain, outbox);
        final var profit = new ProductProfitCalculationRequestHelper(observations, domain, outbox);
        final var approvalRequest = new ApprovalRequest(UUID.randomUUID(), UUID.randomUUID(),
                new IntegrationId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), 1);
        final var amount = new Money(BigDecimal.TEN);
        final var quote = new ProfitCalculationRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new MemberId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), amount, amount,
                MembershipGrade.LEVEL_0);
        approval.acceptIntegration(approvalRequest);
        profit.calculateProfit(quote);
        final var original = outbox.pending();

        final var failing = new ProductOutboundAdapter(outbox, envelope -> {
            throw new IllegalStateException("모의 전송 실패");
        });
        assertThrows(IllegalStateException.class, failing::publishPending);
        assertEquals(original, outbox.pending());

        final List<MessageEnvelope<?>> sent = new ArrayList<>();
        final var publisher = new ProductOutboundAdapter(outbox, sent::add);
        publisher.publishPending();
        final var first = List.copyOf(sent);
        assertEquals(2, first.size());
        assertEquals(approvalRequest.sagaId(), first.getFirst().sagaId());
        assertEquals(quote.flowId(), first.getLast().flowId());

        outbox.findApprovalResponse(approvalRequest.sagaId(), false).orElseThrow();
        outbox.findProfitResponse(quote.sagaId()).orElseThrow();
        assertTrue(outbox.pending().isEmpty());
        approval.acceptIntegration(approvalRequest);
        profit.calculateProfit(quote);
        publisher.publishPending();
        assertEquals(first, sent.subList(2, 4));
        assertTrue(outbox.pending().isEmpty());
    }
}
