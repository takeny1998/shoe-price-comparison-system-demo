package demo.opportunity.application;

import demo.opportunity.application.ports.input.OpportunityMessageListener;
import demo.opportunity.application.ports.output.ContributionCommitPort;
import demo.opportunity.application.ports.output.ContributionCommitPort.ContributionResponse;
import demo.opportunity.application.ports.output.ContributionRepository;
import demo.opportunity.application.ports.output.OpportunityRepository;
import demo.opportunity.application.ports.output.ReleaseRepository;
import demo.opportunity.application.ports.output.ReleaseRepository.NotificationOutboxMessage;
import demo.opportunity.domain.ContributionDomainService;
import demo.opportunity.domain.entity.Contribution.ContributionReleasedEvent;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import java.util.LinkedHashSet;
import java.util.List;
import demo.opportunity.domain.ContributionDomainService.ContributionEvent;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.valueobject.ContributionStatus;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ContributionMessageListenerImpl implements OpportunityMessageListener {
    private final ContributionRepository contributions;
    private final OpportunityRepository opportunities;
    private final ContributionCommitPort commits;
    private final ContributionDomainService domain;
    private final ReleaseRepository releases;
    private final ContributionDataMapper mapper = new ContributionDataMapper();

    public ContributionMessageListenerImpl(final ContributionRepository contributions,
                                           final OpportunityRepository opportunities,
                                           final ContributionCommitPort commits,
                                           final ContributionDomainService domain, final ReleaseRepository releases) {
        this.contributions = contributions;
        this.opportunities = opportunities;
        this.commits = commits;
        this.domain = domain;
        this.releases = releases;
    }

    @Override
    public void createContribution(final ContributionRequest request) {
        if (commits.replayResponse(request.sagaId(), false)) {
            return;
        }
        final Contribution contribution = mapper.toContribution(request);
        final ContributionEvent event = domain.createContribution(contribution,
                opportunities.findAllByMarket(contribution.marketId()));
        commits.commit(event, new ContributionResponse(UUID.randomUUID(), request.flowId(), request.sagaId(), request.integrationId(),
                contribution.id(), contribution.status(), event.failures()));
    }

    @Override
    public void cancelContribution(final CancellationRequest request) {
        if (commits.replayResponse(request.sagaId(), true)) {
            return;
        }
        final Contribution contribution = contributions.findByIntegrationId(request.integrationId()).orElseThrow();
        final Map<IntegrationId, ContributionStatus> predecessorStatuses = contribution.histories().stream()
                .filter(OpportunityHistory::active)
                .map(history -> history.previous().integrationId())
                .distinct()
                .collect(Collectors.toMap(Function.identity(),
                        id -> contributions.findByIntegrationId(id).orElseThrow().status()));
        final ContributionEvent event = domain.cancelContribution(contribution,
                opportunities.findAllByIds(contribution.histories().stream().map(OpportunityHistory::opportunityId).toList()),
                predecessorStatuses);
        commits.commit(event, new ContributionResponse(UUID.randomUUID(), request.flowId(), request.sagaId(), request.integrationId(),
                contribution.id(), contribution.status(), event.failures()));
    }

    @Override
    public void releaseProfits(final ReleaseRequest request) {
        final Contribution contribution = contributions.findByIntegrationId(request.integrationId()).orElseThrow();
        if (!domain.canReleaseProfits(contribution)) {
            return;
        }
        final var affected = new LinkedHashSet<CatalogEntryId>();
        affected.add(contribution.line().catalogEntryId());
        for (final OpportunityHistory history : contribution.histories()) {
            affected.add(history.entryId());
        }
        final List<CatalogEntryId> entryIds = List.copyOf(affected);
        final ContributionReleasedEvent event = domain.releaseProfits(
                contribution, entryIds, opportunities.findAllByCatalogEntries(entryIds));
        final List<NotificationOutboxMessage> messages = event.profits().stream()
                .map(profit -> new NotificationOutboxMessage(UUID.randomUUID(), request.flowId(), request.sagaId(), profit))
                .toList();
        releases.commitRelease(event.contribution(), event.profits(), messages);
    }
}
