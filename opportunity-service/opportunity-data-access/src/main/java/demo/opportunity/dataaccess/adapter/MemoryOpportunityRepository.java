package demo.opportunity.dataaccess.adapter;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitView;
import demo.opportunity.application.ports.output.message.OpportunityOutbox;
import demo.opportunity.application.ports.output.message.OpportunityOutbox.ContributionResponse;
import demo.opportunity.application.ports.output.repository.ContributionCommitPort;
import demo.opportunity.application.ports.output.repository.ContributionRepository;
import demo.opportunity.application.ports.output.repository.OpportunityRepository;
import demo.opportunity.application.ports.output.repository.PublicationCommitOutputPort;
import demo.opportunity.application.ports.output.repository.ReleasedProfitIndexPort;
import demo.opportunity.application.ports.output.repository.ReleasedProfitReadPort;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper.ContributionSnapshot;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper.MarketSnapshot;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.valueobject.OpportunityId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class MemoryOpportunityRepository implements ContributionRepository, OpportunityRepository,
        ContributionCommitPort, PublicationCommitOutputPort, ReleasedProfitReadPort, ReleasedProfitIndexPort,
        OpportunityOutbox {
    private record ContributionRow(ContributionSnapshot snapshot, UUID sagaId) {}
    private record CandidateRow(Candidate candidate, boolean delivered) {}

    private record State(Map<IntegrationId, ContributionRow> contributions, Map<OpportunityId, MarketSnapshot> markets,
                         Map<UUID, List<ProfitView>> projection, Map<IntegrationId, List<ProfitView>> published,
                         List<ContributionResponse> responses, Map<UUID, CandidateRow> candidates, Set<UUID> removed) {}

    private final OpportunityDataAccessMapper mapper;
    private State state = new State(Map.of(), Map.of(), Map.of(), Map.of(), List.of(), Map.of(), Set.of());
    private boolean failNextPublication;

    public MemoryOpportunityRepository(OpportunityDataAccessMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<Contribution> byIntegration(IntegrationId id) {
        return Optional.ofNullable(state.contributions().get(id)).map(row -> mapper.toDomain(row.snapshot()));
    }

    @Override
    public List<Contribution> inMarketOrder(ProductMarketId market) {
        return state.contributions().values().stream().map(ContributionRow::snapshot)
                .filter(row -> row.marketId().equals(market)).map(mapper::toDomain).toList();
    }

    @Override
    public boolean matchesSaga(IntegrationId id, UUID sagaId) {
        return state.contributions().get(id).sagaId().equals(sagaId);
    }

    @Override
    public List<Opportunity> byMarket(ProductMarketId market) {
        return state.markets().values().stream().filter(row -> row.market().equals(market))
                .map(mapper::toDomain).toList();
    }

    @Override
    public List<Opportunity> byIds(Set<OpportunityId> ids) {
        return ids.stream().map(state.markets()::get).map(mapper::toDomain).toList();
    }

    @Override
    public List<Opportunity> byEntries(Set<CatalogEntryId> entries) {
        return state.markets().values().stream().filter(row -> entries.contains(row.entryId()))
                .map(mapper::toDomain).toList();
    }

    @Override
    public void commit(Contribution contribution, List<Opportunity> changedMarkets, ContributionResponse response) {
        LinkedHashMap<IntegrationId, ContributionRow> contributions = new LinkedHashMap<>(state.contributions());
        contributions.put(contribution.integrationId(),
                new ContributionRow(mapper.toSnapshot(contribution, contribution.profits()), response.sagaId()));
        LinkedHashMap<OpportunityId, MarketSnapshot> markets = new LinkedHashMap<>(state.markets());
        changedMarkets.forEach(market -> markets.put(market.id(), mapper.toSnapshot(market)));
        ArrayList<ContributionResponse> responses = new ArrayList<>(state.responses());
        responses.add(response);
        state = new State(Collections.unmodifiableMap(contributions), Collections.unmodifiableMap(markets),
                state.projection(), state.published(), List.copyOf(responses), state.candidates(), state.removed());
    }

    @Override
    public boolean commit(ContributionReleasedEvent released, Set<CatalogEntryId> entries,
                          List<ProfitView> publishedRows, List<Candidate> noticeRows) {
        Contribution contribution = released.contribution();
        IntegrationId id = contribution.integrationId();
        LinkedHashMap<IntegrationId, ContributionRow> contributions = new LinkedHashMap<>(state.contributions());
        contributions.put(id, new ContributionRow(mapper.toSnapshot(contribution, released.profits()),
                contributions.get(id).sagaId()));
        LinkedHashMap<UUID, List<ProfitView>> projection = new LinkedHashMap<>(state.projection());
        entries.forEach(entry -> projection.put(entry.value(), publishedRows.stream()
                .filter(row -> row.entryId().equals(entry.value())).toList()));
        LinkedHashMap<IntegrationId, List<ProfitView>> history = new LinkedHashMap<>(state.published());
        history.put(id, List.copyOf(publishedRows));
        LinkedHashMap<UUID, CandidateRow> candidates = new LinkedHashMap<>(state.candidates());
        noticeRows.forEach(notice -> candidates.put(notice.profit().profitId(), new CandidateRow(notice, false)));

        if (failNextPublication) {
            failNextPublication = false;
            return false;
        }
        state = new State(Collections.unmodifiableMap(contributions), state.markets(), Map.copyOf(projection),
                Map.copyOf(history), state.responses(), Collections.unmodifiableMap(candidates), state.removed());
        return true;
    }

    @Override
    public List<ProfitView> byEntry(UUID entryId) {
        return state.projection().getOrDefault(entryId, List.of());
    }

    @Override
    public void removeCurrentByBinding(String text, UUID eventId) {
        if (state.removed().contains(eventId)) {
            return;
        }
        LinkedHashMap<UUID, List<ProfitView>> projection = new LinkedHashMap<UUID, List<ProfitView>>();
        state.projection().forEach((entry, rows) -> projection.put(entry, rows.stream()
                .filter(row -> !row.buy().bindingText().equals(text) && !row.sell().bindingText().equals(text)).toList()));
        HashSet<UUID> removed = new HashSet<>(state.removed());
        removed.add(eventId);
        state = new State(state.contributions(), state.markets(), Map.copyOf(projection), state.published(), state.responses(),
                state.candidates(), Set.copyOf(removed));
    }

    @Override
    public Optional<ContributionResponse> nextResponse() {
        return state.responses().stream().findFirst();
    }

    @Override
    public void delivered(ContributionResponse response) {
        ArrayList<ContributionResponse> responses = new ArrayList<>(state.responses());
        responses.remove(response);
        state = new State(state.contributions(), state.markets(), state.projection(), state.published(),
                List.copyOf(responses), state.candidates(), state.removed());
    }

    @Override
    public Optional<Candidate> nextCandidate() {
        return state.candidates().values().stream().filter(row -> !row.delivered()).map(CandidateRow::candidate).findFirst();
    }

    @Override
    public void delivered(Candidate candidate) {
        LinkedHashMap<UUID, CandidateRow> candidates = new LinkedHashMap<>(state.candidates());
        candidates.put(candidate.profit().profitId(), new CandidateRow(candidate, true));
        state = new State(state.contributions(), state.markets(), state.projection(), state.published(),
                state.responses(), Collections.unmodifiableMap(candidates), state.removed());
    }

    public Optional<List<ProfitView>> published(IntegrationId id) {
        return Optional.ofNullable(state.published().get(id));
    }

    public boolean delivered(UUID profitId) {
        return state.candidates().get(profitId).delivered();
    }

    public void failNextPublication() {
        failNextPublication = true;
    }
}
