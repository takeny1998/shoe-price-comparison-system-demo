package demo.integration.dataaccess;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.integration.application.IntegrationApprovalSaga;
import demo.integration.application.IntegrationContributionSaga;
import demo.integration.application.IntegrationCreateHelper;
import demo.integration.application.IntegrationDataMapper;
import demo.integration.application.IntegrationMessageListenerImpl;
import demo.integration.application.ports.input.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.input.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.input.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Approval;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Cancellation;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Release;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

final class IntegrationSagaTest {
    private static final Instant NOW = Instant.parse("2026-12-05T03:00:00Z");
    private final MemoryIntegrationRepository store = new MemoryIntegrationRepository();
    private final IntegrationDomainServiceImpl domain = new IntegrationDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC));
    private final IntegrationDataMapper mapper = new IntegrationDataMapper();
    private final IntegrationMessageListenerImpl listener = new IntegrationMessageListenerImpl(store,
            new IntegrationCreateHelper(store, domain, mapper), new IntegrationContributionSaga(store, store, mapper),
            new IntegrationApprovalSaga(store, store, domain, mapper));

    @Test
    void duplicateCreationAndResponsesProduceOneApprovalAndOneRelease() {
        final CreationRequest request = request();
        listener.createIntegration(request);
        listener.createIntegration(request);
        final var started = store.pending().getFirst();
        assertEquals(1, store.pending().size());
        final IntegrationId id = store.findByFlowId(request.flowId()).orElseThrow();
        assertEquals(IntegrationStatus.PENDING, store.findById(id).orElseThrow().status());
        store.markPublished(started.messageId());

        final var contribution = new ContributionResponse(started.sagaId(), id, UUID.randomUUID(), List.of());
        listener.onContributionCompleted(contribution);
        listener.onContributionCompleted(contribution);
        final var approval = store.pending().getFirst();
        assertEquals(1, store.pending().size());
        assertInstanceOf(Approval.class, approval.payload());
        store.markPublished(approval.messageId());

        final var response = new ApprovalResponse(approval.sagaId(), id, List.of());
        listener.onIntegrationApproved(response);
        listener.onIntegrationApproved(response);
        listener.onIntegrationFailed(response);
        assertEquals(1, store.pending().size());
        assertInstanceOf(Release.class, store.pending().getFirst().payload());
        assertEquals(IntegrationStatus.APPROVED, store.findById(id).orElseThrow().status());
    }

    @Test
    void failedApprovalWaitsForTheCorrelatedCompensationResponse() {
        final CreationRequest request = request();
        listener.createIntegration(request);
        final var started = store.pending().getFirst();
        store.markPublished(started.messageId());
        final IntegrationId id = store.findByFlowId(request.flowId()).orElseThrow();
        final var contribution = new ContributionResponse(started.sagaId(), id, UUID.randomUUID(), List.of());
        listener.onContributionCompleted(contribution);
        store.markPublished(store.pending().getFirst().messageId());

        final var approval = new ApprovalResponse(started.sagaId(), id, List.of("해석 불일치"));
        listener.onIntegrationFailed(approval);
        listener.onIntegrationFailed(approval);
        listener.onIntegrationApproved(approval);
        listener.onContributionCancelled(new ContributionResponse(started.sagaId(), id, UUID.randomUUID(), List.of()));
        assertEquals(IntegrationStatus.CANCELLING, store.findById(id).orElseThrow().status());
        assertEquals(1, store.pending().size());
        assertInstanceOf(Cancellation.class, store.pending().getFirst().payload());

        listener.onContributionCancelled(contribution);
        listener.onContributionCancelled(contribution);
        assertEquals(IntegrationStatus.CANCELLED, store.findById(id).orElseThrow().status());
        assertEquals(List.of("해석 불일치"), store.findById(id).orElseThrow().failures());
    }

    private CreationRequest request() {
        return new CreationRequest(UUID.randomUUID(), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                1, new ProductMarketId("BUY-A", "001"), TradeType.BUYING, new CatalogEntryId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), NOW, NOW.plusSeconds(60));
    }
}
