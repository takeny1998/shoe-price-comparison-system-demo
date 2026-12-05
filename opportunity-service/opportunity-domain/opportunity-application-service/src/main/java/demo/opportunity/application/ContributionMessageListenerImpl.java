package demo.opportunity.application;

import demo.opportunity.application.ports.input.OpportunityMessageListener;
import demo.opportunity.application.ports.output.ContributionCommitPort;
import demo.opportunity.application.ports.output.ContributionCommitPort.ContributionResponse;
import demo.opportunity.application.ports.output.ContributionRepository;
import demo.opportunity.application.ports.output.OpportunityRepository;
import demo.opportunity.domain.ContributionDomainService;
import demo.opportunity.domain.ContributionDomainService.ContributionEvent;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.OpportunityHistory;
import java.util.UUID;

public final class ContributionMessageListenerImpl implements OpportunityMessageListener {
    private final ContributionRepository contributions;
    private final OpportunityRepository opportunities;
    private final ContributionCommitPort commits;
    private final ContributionDomainService domain;
    private final ContributionDataMapper mapper = new ContributionDataMapper();

    public ContributionMessageListenerImpl(final ContributionRepository contributions,
                                           final OpportunityRepository opportunities,
                                           final ContributionCommitPort commits,
                                           final ContributionDomainService domain) {
        this.contributions = contributions;
        this.opportunities = opportunities;
        this.commits = commits;
        this.domain = domain;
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
        final ContributionEvent event = domain.cancelContribution(contribution,
                opportunities.findAllByIds(contribution.histories().stream().map(OpportunityHistory::opportunityId).toList()));
        commits.commit(event, new ContributionResponse(UUID.randomUUID(), request.flowId(), request.sagaId(), request.integrationId(),
                contribution.id(), contribution.status(), event.failures()));
    }

    @Override
    public void releaseProfits(final ReleaseRequest request) {
        throw new UnsupportedOperationException("공개 확정 저장 경로는 CP06에서 연결합니다.");
    }
}
