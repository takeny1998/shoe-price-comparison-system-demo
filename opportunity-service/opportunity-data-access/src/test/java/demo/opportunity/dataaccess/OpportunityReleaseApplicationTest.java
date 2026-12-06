package demo.opportunity.dataaccess;

import org.junit.jupiter.api.AfterAll;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.Validation;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.messaging.MessageEnvelope;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.ProfitApplicationService;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ReleaseRequest;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.OpportunityOutboundAdapter;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OpportunityReleaseApplicationTest {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }

    private static final Instant NOW = Instant.parse("2026-12-05T04:00:00Z");
    private final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());

    @Test
    void eachFailureBeforeTheStateSwapLeavesReleaseProfitAndNoticeAbsent() {
        for (final boolean beforeMapping : List.of(true, false)) {
            final AtomicBoolean fail = new AtomicBoolean(false);
            final Runnable check = () -> {
                if (fail.get()) {
                    throw new IllegalStateException("확정 전 실패");
                }
            };
            final Runnable pass = () -> {};
            final MemoryOpportunityStore store = new MemoryOpportunityStore(beforeMapping ? check : pass, beforeMapping ? pass : check);
            final ContributionMessageListenerImpl listener = listener(store);
            final ReleaseRequest request = seed(listener);
            final ProfitApplicationService query = new ProfitApplicationService(store);
            fail.set(true);

            assertTrue(query.find(new ProfitQuery(entry)).isEmpty());
            assertThrows(IllegalStateException.class, () -> listener.releaseProfits(request));
            assertTrue(store.findByIntegrationId(request.integrationId()).orElseThrow().releasedAt().isEmpty());
            assertTrue(query.find(new ProfitQuery(entry)).isEmpty());
            assertTrue(store.pendingNotices().isEmpty());

            fail.set(false);
            listener.releaseProfits(request);
            listener.releaseProfits(request);
            assertTrue(store.findByIntegrationId(request.integrationId()).orElseThrow().releasedAt().isPresent());
            assertEquals(1, query.find(new ProfitQuery(entry)).size());
            assertEquals(1, store.pendingNotices().size());
        }
    }

    @Test
    void transportFailureKeepsReleasedStateAndRetriesTheSameNotice() {
        final MemoryOpportunityStore store = new MemoryOpportunityStore();
        final ContributionMessageListenerImpl listener = listener(store);
        final ReleaseRequest request = seed(listener);
        listener.releaseProfits(request);
        store.pendingResponses().forEach(store::markResponsePublished);
        final UUID noticeId = store.pendingNotices().getFirst().messageId();
        final OpportunityOutboundAdapter failed = new OpportunityOutboundAdapter(store, store, message -> {
            throw new IllegalStateException("전달 실패");
        });
        assertThrows(IllegalStateException.class, failed::publishPending);
        assertEquals(noticeId, store.pendingNotices().getFirst().messageId());
        assertTrue(store.findByIntegrationId(request.integrationId()).orElseThrow().releasedAt().isPresent());
        assertEquals(1, new ProfitApplicationService(store).find(new ProfitQuery(entry)).size());

        final List<MessageEnvelope<?>> published = new ArrayList<>();
        new OpportunityOutboundAdapter(store, store, published::add).publishPending();
        assertEquals(noticeId, published.getFirst().messageId());
        assertTrue(store.pendingNotices().isEmpty());
    }

    private ContributionMessageListenerImpl listener(final MemoryOpportunityStore store) {
        final ContributionDomainServiceImpl domain = new ContributionDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC), new OpportunityDomainServiceImpl());
        return new ContributionMessageListenerImpl(store, store, store, domain, store, store, store, VALIDATION.getValidator());
    }

    private ReleaseRequest seed(final ContributionMessageListenerImpl listener) {
        final ContributionRequest buy = contribution(false, "BUY-A", 10);
        final ContributionRequest sell = contribution(true, "SELL-B", 15);
        listener.createContribution(buy);
        listener.createContribution(sell);
        return new ReleaseRequest(sell.flowId(), sell.sagaId(), sell.integrationId());
    }

    private ContributionRequest contribution(final boolean selling, final String market, final long price) {
        final Money money = new Money(BigDecimal.valueOf(price));
        return new ContributionRequest(UUID.randomUUID(), UUID.randomUUID(), new IntegrationId(UUID.randomUUID()),
                new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), 1,
                new ProductMarketId(market, "001"), entry, selling ? money : null, selling ? null : money,
                NOW.minusSeconds(30), NOW.minusSeconds(10), NOW.plusSeconds(90));
    }
}
