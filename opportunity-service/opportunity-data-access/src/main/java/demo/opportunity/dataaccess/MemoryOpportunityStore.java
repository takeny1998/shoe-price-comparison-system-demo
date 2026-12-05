package demo.opportunity.dataaccess;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.application.ports.output.ContributionCommitPort;
import demo.opportunity.application.ports.output.ContributionRepository;
import demo.opportunity.application.ports.output.OpportunityRepository;
import demo.opportunity.application.ports.output.ProfitRepository;
import demo.opportunity.domain.ContributionDomainService.ContributionEvent;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.valueobject.ContributionStatus;
import demo.opportunity.domain.valueobject.OpportunityId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class MemoryOpportunityStore implements
        ContributionRepository, OpportunityRepository, ProfitRepository, ContributionCommitPort {
    private final ContributionDataAccessMapper contributionMapper = new ContributionDataAccessMapper();
    private final OpportunityDataAccessMapper opportunityMapper = new OpportunityDataAccessMapper();
    private final ProfitDataAccessMapper profitMapper = new ProfitDataAccessMapper();
    private State state = new State(Map.of(), Map.of(), Map.of(), Map.of());
    private final Map<ResponseKey, ContributionResponse> pending = new HashMap<>();

    @Override
    public Optional<Contribution> findByIntegrationId(final IntegrationId id) {
        return Optional.ofNullable(state.contributions().get(id)).map(contributionMapper::toDomain);
    }

    @Override
    public List<Opportunity> findAllByMarket(final ProductMarketId marketId) {
        return state.opportunities().values().stream().filter(snapshot -> snapshot.marketId().equals(marketId))
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public List<Opportunity> findAllByCatalogEntries(final List<CatalogEntryId> entryIds) {
        return state.opportunities().values().stream().filter(snapshot -> entryIds.contains(snapshot.entryId()))
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public List<Opportunity> findAllByIds(final List<OpportunityId> opportunityIds) {
        return opportunityIds.stream().map(state.opportunities()::get).filter(java.util.Objects::nonNull)
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public List<Profit> findAll(final CatalogEntryId entryId) {
        return state.profits().values().stream().filter(profit -> profit.entryId().equals(entryId))
                .map(profitMapper::toDomain).toList();
    }

    @Override
    public boolean replayResponse(final UUID sagaId, final boolean cancellation) {
        final ResponseKey key = new ResponseKey(sagaId, cancellation);
        final ContributionResponse response = state.responses().get(key);
        if (response == null) {
            return false;
        }
        pending.putIfAbsent(key, response);
        return true;
    }

    @Override
    public void commit(final ContributionEvent event, final ContributionResponse response) {
        final var nextContributions = new HashMap<>(state.contributions());
        final var nextOpportunities = new HashMap<>(state.opportunities());
        final var nextResponses = new HashMap<>(state.responses());
        final var key = new ResponseKey(response.sagaId(), response.status() == ContributionStatus.CANCELLED);
        nextContributions.put(event.contribution().integrationId(), contributionMapper.toSnapshot(event.contribution()));
        for (final Opportunity opportunity : event.changed()) {
            nextOpportunities.put(opportunity.id(), opportunityMapper.toSnapshot(opportunity));
        }
        nextResponses.put(key, response);
        state = new State(Map.copyOf(nextContributions), Map.copyOf(nextOpportunities),
                state.profits(), Map.copyOf(nextResponses));
        pending.put(key, response);
    }

    public List<ContributionResponse> pendingResponses() {
        return List.copyOf(pending.values());
    }

    public void markResponsePublished(final ContributionResponse response) {
        pending.remove(new ResponseKey(response.sagaId(), response.status() == ContributionStatus.CANCELLED));
    }

    private record ResponseKey(UUID sagaId, boolean cancellation) {}

    private record State(Map<IntegrationId, ContributionSnapshot> contributions,
                         Map<OpportunityId, OpportunitySnapshot> opportunities, Map<ProfitId, ProfitSnapshot> profits,
                         Map<ResponseKey, ContributionResponse> responses) {}
}
