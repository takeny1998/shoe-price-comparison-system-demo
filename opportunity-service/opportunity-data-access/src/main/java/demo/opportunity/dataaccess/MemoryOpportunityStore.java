package demo.opportunity.dataaccess;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.ports.output.repository.ContributionRepository;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.opportunity.application.ports.output.repository.OpportunityRepository;
import demo.opportunity.application.ports.output.transaction.OpportunityTransaction;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository;
import demo.opportunity.application.ports.output.repository.ProfitRepository;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.Profit;
import demo.common.domain.valueobject.ContributionStatus;
import demo.opportunity.domain.valueobject.OpportunityId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemoryOpportunityStore implements ContributionRepository, OpportunityRepository,
        ProfitRepository, IntegrationOutboxRepository, NotificationOutboxRepository, OpportunityTransaction {
    private final ContributionDataAccessMapper contributionMapper = new ContributionDataAccessMapper();
    private final OpportunityDataAccessMapper opportunityMapper = new OpportunityDataAccessMapper();
    private final ProfitDataAccessMapper profitMapper = new ProfitDataAccessMapper();
    private State state = new State();
    private final Runnable beforeProfitSnapshots;
    private final Runnable beforeCommit;

    public MemoryOpportunityStore() {
        this(() -> {}, () -> {});
    }

    @Override
    public synchronized void execute(final Runnable operation) {
        final State previous = state;
        state = previous.copy();
        boolean committed = false;
        try {
            operation.run();
            beforeCommit.run();
            committed = true;
        } finally {
            if (!committed) {
                state = previous;
            }
        }
    }

    @Override
    public synchronized Optional<Contribution> findByIntegrationId(final IntegrationId id) {
        return Optional.ofNullable(state.contributions().get(id)).map(contributionMapper::toDomain);
    }

    @Override
    public synchronized void save(final Contribution contribution) {
        state.contributions().put(contribution.integrationId(), contributionMapper.toSnapshot(contribution));
    }

    @Override
    public synchronized List<Opportunity> findAllByMarket(final ProductMarketId marketId) {
        return state.opportunities().values().stream().filter(snapshot -> snapshot.marketId().equals(marketId))
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public synchronized List<Opportunity> findAllByCatalogEntries(final List<CatalogEntryId> entryIds) {
        return state.opportunities().values().stream().filter(snapshot -> entryIds.contains(snapshot.entryId()))
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public synchronized List<Opportunity> findAllByIds(final List<OpportunityId> opportunityIds) {
        return opportunityIds.stream().map(state.opportunities()::get).filter(java.util.Objects::nonNull)
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public synchronized void saveOpportunities(final List<Opportunity> opportunities) {
        for (final Opportunity opportunity : opportunities) {
            state.opportunities().put(opportunity.id(), opportunityMapper.toSnapshot(opportunity));
        }
    }

    @Override
    public synchronized List<Profit> findAll(final CatalogEntryId entryId) {
        return state.profits().values().stream().filter(profit -> profit.entryId().equals(entryId))
                .map(profitMapper::toDomain).toList();
    }

    @Override
    public synchronized void saveProfits(final List<Profit> profits) {
        beforeProfitSnapshots.run();
        for (final Profit profit : profits) {
            state.profits().put(profit.id(), profitMapper.toSnapshot(profit));
        }
    }

    @Override
    public synchronized Optional<ContributionResponse> findResponse(final UUID sagaId, final boolean cancellation) {
        return Optional.ofNullable(state.responses().get(new ResponseKey(sagaId, cancellation)));
    }

    @Override
    public synchronized void queueResponse(final ContributionResponse response) {
        state.pendingResponses().putIfAbsent(response.messageId(), response);
    }

    @Override
    public synchronized void saveResponse(final ContributionResponse response) {
        final ResponseKey key = new ResponseKey(response.sagaId(), response.status() == ContributionStatus.CANCELLED);
        state.responses().put(key, response);
        state.pendingResponses().put(response.messageId(), response);
    }

    @Override
    public synchronized List<ContributionResponse> pendingResponses() {
        return List.copyOf(state.pendingResponses().values());
    }

    @Override
    public synchronized void markResponsePublished(final ContributionResponse response) {
        state.pendingResponses().remove(response.messageId());
    }

    @Override
    public synchronized void saveNotice(final NotificationOutboxMessage message) {
        state.notices().put(message.messageId(), message);
    }

    @Override
    public synchronized List<NotificationOutboxMessage> pendingNotices() {
        return List.copyOf(state.notices().values());
    }

    @Override
    public synchronized void markNoticePublished(final UUID messageId) {
        state.notices().remove(messageId);
    }

    private record ResponseKey(UUID sagaId, boolean cancellation) {}

    private record State(Map<IntegrationId, ContributionSnapshot> contributions,
                         Map<OpportunityId, OpportunitySnapshot> opportunities, Map<ProfitId, ProfitSnapshot> profits,
                         Map<ResponseKey, ContributionResponse> responses, Map<UUID, ContributionResponse> pendingResponses,
                         Map<UUID, NotificationOutboxMessage> notices) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new LinkedHashMap<>(), new LinkedHashMap<>());
        }

        private State copy() {
            return new State(new HashMap<>(contributions), new HashMap<>(opportunities), new HashMap<>(profits),
                    new HashMap<>(responses), new LinkedHashMap<>(pendingResponses), new LinkedHashMap<>(notices));
        }
    }
}
