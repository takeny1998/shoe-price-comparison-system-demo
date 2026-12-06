package demo.opportunity.dataaccess;

import static org.junit.jupiter.api.Assertions.assertThrows;
import demo.opportunity.domain.exception.OpportunityNotFoundException;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.ports.input.OpportunityMessageListener.CancellationRequest;
import demo.opportunity.application.ports.input.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.application.ports.output.ContributionCommitPort.ContributionResponse;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.ContributionStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OpportunityCompensationApplicationTest {
    @Test
    void missingCancellationTargetDoesNotCreateAResponse() {
        final MemoryOpportunityStore store = new MemoryOpportunityStore();
        final ContributionDomainServiceImpl domain = new ContributionDomainServiceImpl(
                Clock.systemUTC(), new OpportunityDomainServiceImpl());
        final ContributionMessageListenerImpl listener = new ContributionMessageListenerImpl(store, store, store, domain, store);
        final IntegrationId missing = new IntegrationId(UUID.randomUUID());
        final CancellationRequest request = new CancellationRequest(UUID.randomUUID(), UUID.randomUUID(), missing);
        final OpportunityNotFoundException failure = assertThrows(OpportunityNotFoundException.class,
                () -> listener.cancelContribution(request));
        assertTrue(failure.getMessage().contains(missing.toString()));
        assertTrue(store.pendingResponses().isEmpty());
    }

    @Test
    void storedRoundIdentityDistinguishesRevisionsWithTheSameObservationAndTimestamp() {
        final Instant integratedAt = Instant.parse("2026-12-05T04:00:00Z");
        final MemoryOpportunityStore store = new MemoryOpportunityStore();
        final ContributionDomainServiceImpl domain = new ContributionDomainServiceImpl(
                Clock.fixed(integratedAt, ZoneOffset.UTC), new OpportunityDomainServiceImpl());
        final ContributionMessageListenerImpl listener = new ContributionMessageListenerImpl(store, store, store, domain, store);
        final ProductMarketId market = new ProductMarketId("BUY-A", "001");
        final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());
        final ProductId productId = new ProductId(UUID.randomUUID());
        final ObservationId observationId = new ObservationId(UUID.randomUUID());
        final ContributionRequest first = new ContributionRequest(UUID.randomUUID(), UUID.randomUUID(), new IntegrationId(UUID.randomUUID()),
                productId, observationId, 1, market, entry, null, new Money(BigDecimal.TEN),
                integratedAt, integratedAt, integratedAt.plusSeconds(90));
        final ContributionRequest second = new ContributionRequest(UUID.randomUUID(), UUID.randomUUID(), new IntegrationId(UUID.randomUUID()),
                productId, observationId, 2, market, entry, null, new Money(BigDecimal.TEN),
                integratedAt, integratedAt, integratedAt.plusSeconds(90));
        listener.createContribution(first);
        listener.createContribution(second);

        listener.cancelContribution(new CancellationRequest(first.flowId(), first.sagaId(), first.integrationId()));
        final Opportunity active = store.findAllByMarket(market).getFirst();
        assertTrue(active.isActive());
        assertEquals(second.integrationId(), active.state().orElseThrow().integrationId());

        final CancellationRequest cancel = new CancellationRequest(second.flowId(), second.sagaId(), second.integrationId());
        listener.cancelContribution(cancel);
        assertFalse(store.findAllByMarket(market).getFirst().isActive());
        assertEquals(ContributionStatus.CANCELLED, store.findByIntegrationId(first.integrationId()).orElseThrow().status());
        assertEquals(ContributionStatus.CANCELLED, store.findByIntegrationId(second.integrationId()).orElseThrow().status());

        final ContributionResponse response = store.pendingResponses().stream()
                .filter(message -> message.integrationId().equals(second.integrationId()))
                .filter(message -> message.status() == ContributionStatus.CANCELLED)
                .findFirst().orElseThrow();
        store.markResponsePublished(response);
        listener.cancelContribution(cancel);
        assertTrue(store.pendingResponses().contains(response));
        assertEquals(second.integrationId(), store.findAllByMarket(market).getFirst().state().orElseThrow().integrationId());
    }
}
