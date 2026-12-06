package demo.integration.application;

import lombok.RequiredArgsConstructor;

import demo.integration.application.ports.input.IntegrationMessageListener;
import demo.integration.application.ports.output.IntegrationRepository;

@RequiredArgsConstructor
public final class IntegrationMessageListenerImpl implements IntegrationMessageListener {
    private final IntegrationRepository repository;
    private final IntegrationCreateHelper creation;
    private final IntegrationContributionSaga contribution;
    private final IntegrationApprovalSaga approval;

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
