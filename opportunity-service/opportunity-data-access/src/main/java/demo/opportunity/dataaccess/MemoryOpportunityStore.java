package demo.opportunity.dataaccess;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.application.ports.output.ContributionCommitPort;
import demo.opportunity.application.ports.output.ContributionCommitPort.ContributionResponse;
import demo.opportunity.application.ports.output.ContributionRepository;
import demo.opportunity.application.ports.output.OpportunityRepository;
import demo.opportunity.application.ports.output.ProfitRepository;
import demo.opportunity.application.ports.output.ReleaseRepository;
import demo.opportunity.application.ports.output.ReleaseRepository.NotificationOutboxMessage;
import demo.opportunity.domain.ContributionDomainService.ContributionEvent;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.valueobject.ContributionStatus;
import demo.opportunity.domain.valueobject.OpportunityId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemoryOpportunityStore implements
        ContributionRepository, OpportunityRepository, ProfitRepository, ContributionCommitPort, ReleaseRepository {
    private final ContributionDataAccessMapper contributionMapper = new ContributionDataAccessMapper();
    private final OpportunityDataAccessMapper opportunityMapper = new OpportunityDataAccessMapper();
    private final ProfitDataAccessMapper profitMapper = new ProfitDataAccessMapper();
    private final AtomicReference<State> state = new AtomicReference<>(
            new State(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of()));
    private final Runnable beforeProfitSnapshots;
    private final Runnable beforeReleaseCommit;

    public MemoryOpportunityStore() {
        this(() -> {}, () -> {});
    }

    @Override
    public Optional<Contribution> findByIntegrationId(final IntegrationId id) {
        return Optional.ofNullable(state.get().contributions().get(id)).map(contributionMapper::toDomain);
    }

    @Override
    public List<Opportunity> findAllByMarket(final ProductMarketId marketId) {
        return state.get().opportunities().values().stream().filter(snapshot -> snapshot.marketId().equals(marketId))
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public List<Opportunity> findAllByCatalogEntries(final List<CatalogEntryId> entryIds) {
        return state.get().opportunities().values().stream().filter(snapshot -> entryIds.contains(snapshot.entryId()))
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public List<Opportunity> findAllByIds(final List<OpportunityId> opportunityIds) {
        return opportunityIds.stream().map(state.get().opportunities()::get).filter(java.util.Objects::nonNull)
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public List<Profit> findAll(final CatalogEntryId entryId) {
        return state.get().profits().values().stream().filter(profit -> profit.entryId().equals(entryId))
                .map(profitMapper::toDomain).toList();
    }

    @Override
    public synchronized boolean replayResponse(final UUID sagaId, final boolean cancellation) {
        final State before = state.get();
        final ResponseKey key = new ResponseKey(sagaId, cancellation);
        final ContributionResponse response = before.responses().get(key);
        if (response == null) {
            return false;
        }
        final LinkedHashMap<UUID,ContributionResponse> pending = new LinkedHashMap<>(before.pendingResponses());
        pending.putIfAbsent(response.messageId(), response);
        state.set(new State(before.contributions(), before.opportunities(), before.profits(),
                before.responses(), java.util.Collections.unmodifiableMap(pending), before.notices()));
        return true;
    }

    @Override
    public synchronized void commit(final ContributionEvent event, final ContributionResponse response) {
        final State before = state.get();
        final HashMap<IntegrationId,ContributionSnapshot> nextContributions = new HashMap<>(before.contributions());
        final HashMap<OpportunityId,OpportunitySnapshot> nextOpportunities = new HashMap<>(before.opportunities());
        final HashMap<ResponseKey,ContributionResponse> nextResponses = new HashMap<>(before.responses());
        final LinkedHashMap<UUID,ContributionResponse> pending = new LinkedHashMap<>(before.pendingResponses());
        final ResponseKey key = new ResponseKey(response.sagaId(), response.status() == ContributionStatus.CANCELLED);
        nextContributions.put(event.contribution().integrationId(), contributionMapper.toSnapshot(event.contribution()));
        for (final Opportunity opportunity : event.changed()) {
            nextOpportunities.put(opportunity.id(), opportunityMapper.toSnapshot(opportunity));
        }
        nextResponses.put(key, response);
        pending.put(response.messageId(), response);
        state.set(new State(Map.copyOf(nextContributions), Map.copyOf(nextOpportunities), before.profits(),
                Map.copyOf(nextResponses), java.util.Collections.unmodifiableMap(pending), before.notices()));
    }

    @Override
    public List<ContributionResponse> pendingResponses() {
        return List.copyOf(state.get().pendingResponses().values());
    }

    @Override
    public synchronized void markResponsePublished(final ContributionResponse response) {
        final State before = state.get();
        final LinkedHashMap<UUID,ContributionResponse> pending = new LinkedHashMap<>(before.pendingResponses());
        pending.remove(response.messageId());
        state.set(new State(before.contributions(), before.opportunities(), before.profits(), before.responses(),
                java.util.Collections.unmodifiableMap(pending), before.notices()));
    }

    @Override
    public synchronized void commitRelease(final Contribution contribution, final List<Profit> profits,
                                           final List<NotificationOutboxMessage> messages) {
        final State before = state.get();
        final HashMap<IntegrationId,ContributionSnapshot> nextContributions = new HashMap<>(before.contributions());
        nextContributions.put(contribution.integrationId(), contributionMapper.toSnapshot(contribution));
        beforeProfitSnapshots.run();
        final HashMap<ProfitId,ProfitSnapshot> nextProfits = new HashMap<>(before.profits());
        for (final Profit profit : profits) {
            nextProfits.put(profit.id(), profitMapper.toSnapshot(profit));
        }
        final LinkedHashMap<UUID,NotificationOutboxMessage> nextNotices = new LinkedHashMap<>(before.notices());
        for (final NotificationOutboxMessage message : messages) {
            nextNotices.put(message.messageId(), message);
        }
        final State after = new State(Map.copyOf(nextContributions), before.opportunities(), Map.copyOf(nextProfits),
                before.responses(), before.pendingResponses(), java.util.Collections.unmodifiableMap(nextNotices));
        beforeReleaseCommit.run();
        state.set(after);
    }

    @Override
    public List<NotificationOutboxMessage> pendingNotices() {
        return List.copyOf(state.get().notices().values());
    }

    @Override
    public synchronized void markNoticePublished(final UUID messageId) {
        final State before = state.get();
        final LinkedHashMap<UUID,NotificationOutboxMessage> pending = new LinkedHashMap<>(before.notices());
        pending.remove(messageId);
        state.set(new State(before.contributions(), before.opportunities(), before.profits(), before.responses(),
                before.pendingResponses(), java.util.Collections.unmodifiableMap(pending)));
    }

    private record ResponseKey(UUID sagaId, boolean cancellation) {}

    private record State(Map<IntegrationId, ContributionSnapshot> contributions,
                         Map<OpportunityId, OpportunitySnapshot> opportunities, Map<ProfitId, ProfitSnapshot> profits,
                         Map<ResponseKey, ContributionResponse> responses, Map<UUID, ContributionResponse> pendingResponses,
                         Map<UUID, NotificationOutboxMessage> notices) {}
}
