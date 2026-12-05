package demo.integration.application;

import demo.integration.application.ports.input.IntegrationMessageListener;
import demo.integration.application.ports.output.IntegrationRepository;

public final class IntegrationMessageListenerImpl implements IntegrationMessageListener {
    private final IntegrationRepository repository;
    private final IntegrationCreateHelper creation;
    private final IntegrationContributionSaga contribution;
    private final IntegrationApprovalSaga approval;

    public IntegrationMessageListenerImpl(final IntegrationRepository repository,
            final IntegrationCreateHelper creation, final IntegrationContributionSaga contribution,
            final IntegrationApprovalSaga approval) {
        this.repository = repository;
        this.creation = creation;
        this.contribution = contribution;
        this.approval = approval;
    }

    @Override
    public void createIntegration(final CreationRequest request) {
        if (repository.findByFlowId(request.flowId()).isEmpty()) {
            creation.createIntegration(request);
        }
    }

    @Override
    public void onContributionCompleted(final ContributionResponse response) {
        contribution.process(response);
    }

    @Override
    public void onContributionFailed(final ContributionResponse response) {
        contribution.rollback(response, false);
    }

    @Override
    public void onContributionCancelled(final ContributionResponse response) {
        contribution.rollback(response, true);
    }

    @Override
    public void onIntegrationApproved(final ApprovalResponse response) {
        approval.process(response);
    }

    @Override
    public void onIntegrationCancelled(final ApprovalResponse response) {
        approval.rollback(response, true);
    }

    @Override
    public void onIntegrationFailed(final ApprovalResponse response) {
        approval.rollback(response, false);
    }
}
