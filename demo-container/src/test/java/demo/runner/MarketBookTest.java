package demo.runner;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.mapper.OpportunityApplicationMapper;
import demo.opportunity.application.ports.input.OpportunityMessageListener.ReleaseResult;
import demo.opportunity.application.ports.output.repository.OpportunityEvidenceLookup;
import demo.opportunity.application.service.ContributionMessageListenerImpl;
import demo.opportunity.application.service.ProfitApplicationService;
import demo.opportunity.application.service.ProfitBindingChangeHandler;
import demo.opportunity.dataaccess.adapter.MemoryOpportunityRepository;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper;
import demo.opportunity.domain.service.ContributionDomainServiceImpl;
import demo.opportunity.domain.service.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.inbound.OpportunityInbound;
import demo.opportunity.messaging.inbound.ProfitQueryInbound;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.ContributionMessage;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.RoundMessage;
import demo.opportunity.messaging.outbound.OpportunityOutbound;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MarketBookTest {
    private final Instant now = Instant.EPOCH.plusSeconds(60);
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final UUID entry = UUID.randomUUID();
    private final Map<UUID, OpportunityEvidenceLookup.Interpretation> observed = new HashMap<>();
    private final OpportunityEvidenceLookup lookup = new OpportunityEvidenceLookup() {
        public Optional<Ownership> owner(String text) { return Optional.of(new Ownership(entry, false)); }
        public Optional<Interpretation> interpretation(UUID id) { return Optional.ofNullable(observed.get(id)); }
    };
    private final MemoryOpportunityRepository repository = new MemoryOpportunityRepository(new OpportunityDataAccessMapper());
    private final OpportunityMessagingMapper mapper = new OpportunityMessagingMapper();
    private final OpportunityInbound inbound = new OpportunityInbound(new ContributionMessageListenerImpl(
            repository, repository, repository, repository, lookup,
            new ContributionDomainServiceImpl(clock, new OpportunityDomainServiceImpl()),
            new OpportunityApplicationMapper(), clock), new ProfitBindingChangeHandler(repository), mapper);
    private final OpportunityOutbound outbound = new OpportunityOutbound(repository, mapper);

    @Test
    void ignoresAnOlderAuthorityAndSkipsAlreadyCancelledChangesOnRestore() {
        var original = contribute("구매", true, 90, -30, now.plusSeconds(60));
        assertEquals(ReleaseResult.COMMITTED, inbound.release(original));
        var a = contribute("구매", true, 95, -20, now.plusSeconds(60));
        var b = contribute("구매", true, 100, -10, now.plusSeconds(60));
        var stale = contribute("구매", true, 200, -15, now.plusSeconds(60));
        assertEquals("FAILED", repository.byIntegration(new IntegrationId(stale.integrationId())).orElseThrow().status().name());
        assertEquals(100, price("구매"));
        inbound.cancel(a);
        assertEquals(100, price("구매"));
        inbound.cancel(b);
        assertEquals(90, price("구매"));
        inbound.cancel(b);
        assertEquals(90, price("구매"));
        var standalone = contribute("초기값 없음", true, 105, -10, now.plusSeconds(60));
        inbound.cancel(standalone);
        var firstHistory = repository.byIntegration(new IntegrationId(standalone.integrationId())).orElseThrow()
                .histories().getFirst();
        assertNull(firstHistory.observationId());
        assertNull(firstHistory.createdAt());
        var inactive = repository.byMarket(new ProductMarketId("시장", "초기값 없음")).getFirst();
        assertFalse(inactive.isActive());
        assertEquals(now.minusSeconds(10), inactive.authorityAt());
        assertEquals(now, inactive.invalidatedAt());
        var older = contribute("초기값 없음", true, 101, -11, now.plusSeconds(60));
        assertEquals("FAILED", repository.byIntegration(new IntegrationId(older.integrationId())).orElseThrow()
                .status().name());
        assertEquals(now, repository.byIntegration(new IntegrationId(b.integrationId())).orElseThrow()
                .histories().getFirst().createdAt());
        assertThrows(IllegalStateException.class, () -> inbound.cancel(original));
        assertEquals(90, price("구매"));

        var seen = new ArrayList<String>();
        while (outbound.publishResponse(reply -> seen.add(reply.status()))) {
            // 응답의 순서와 배달 의무 수를 확인한다.
        }
        assertEquals(List.of("COMPLETED", "COMPLETED", "COMPLETED", "FAILED", "CANCELLED", "CANCELLED",
                "COMPLETED", "CANCELLED", "FAILED"), seen);
    }

    @Test
    void comparesDistinctMarketPairsAndExcludesTheExpiryBoundary() {
        contribute("매수1", true, 100_000, -20, now.plusSeconds(60));
        contribute("매수2", true, 105_000, -20, now.plusSeconds(60));
        contribute("매도1", false, 120_000, -20, now.plusSeconds(60));
        contribute("매도 만료", false, 150_000, -20, now);
        var pivot = contribute("매도2", false, 125_000, -20, now.plusSeconds(60));
        var query = new ProfitQueryInbound(new ProfitApplicationService(repository, lookup, clock));
        assertTrue(query.find(entry).isEmpty());
        assertEquals(ReleaseResult.COMMITTED, inbound.release(pivot));
        var rows = query.find(entry);
        assertEquals(List.of(15_000, 20_000, 20_000, 25_000),
                rows.stream().map(row -> row.amount().intValueExact()).sorted().toList());
        assertEquals(4, rows.stream().map(row -> List.of(row.buy().marketProductCode(), row.sell().marketProductCode()))
                .distinct().count());
        assertEquals(4, rows.stream().map(row -> row.profitId()).distinct().count());

        var onlyBuy = contribute("매도1", true, 100_000, -10, now.plusSeconds(60));
        contribute("매도2", false, 95_000, -10, now.plusSeconds(60));
        assertEquals(ReleaseResult.COMMITTED, inbound.release(onlyBuy));
        assertTrue(query.find(entry).isEmpty());
    }

    private RoundMessage contribute(String listing, boolean buy, int price, long seconds, Instant until) {
        var observation = UUID.randomUUID();
        var round = new RoundMessage(UUID.randomUUID(), UUID.randomUUID());
        observed.put(observation, new OpportunityEvidenceLookup.Interpretation(entry, 1, listing));
        var amount = BigDecimal.valueOf(price);
        inbound.contribute(new ContributionMessage(round.sagaId(), round.integrationId(), observation, 1, "시장", listing,
                entry, buy ? null : amount, buy ? amount : null, now.plusSeconds(seconds), now, until));
        return round;
    }

    private int price(String listing) {
        return repository.byMarket(new ProductMarketId("시장", listing)).getFirst().minBuyingPrice().amount().intValueExact();
    }
}
