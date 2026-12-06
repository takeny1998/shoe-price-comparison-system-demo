package demo.integration.application;

import demo.integration.application.mapper.IntegrationDataMapper;
import demo.integration.application.saga.IntegrationApprovalSaga;
import demo.integration.application.saga.IntegrationContributionSaga;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import lombok.RequiredArgsConstructor;

import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import demo.integration.application.ports.output.repository.IntegrationCreationOutboxRepository;
import demo.integration.application.ports.output.repository.IntegrationCreationOutboxRepository.CreationResponse;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.transaction.IntegrationTransaction;
import demo.integration.domain.event.IntegrationCreatedEvent;
import java.util.Optional;

@RequiredArgsConstructor
public final class IntegrationMessageListenerImpl implements IntegrationMessageListener {
    private final IntegrationRepository repository;
    private final IntegrationCreateHelper creation;
    private final IntegrationContributionSaga contribution;
    private final IntegrationApprovalSaga approval;
    private final Validator validator;
    private final IntegrationCreationOutboxRepository creationOutbox;
    private final IntegrationTransaction transaction;
    private final IntegrationDataMapper mapper;

    @Override
    public void createIntegration(final CreationRequest request) {
        final Set<ConstraintViolation<CreationRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        transaction.execute(() -> {
            final Optional<CreationResponse> response = creationOutbox.findCreationResponse(request.flowId());
            if (response.isPresent()) {
                creationOutbox.queueCreationResponse(response.get());
                return;
            }
            if (repository.findByFlowId(request.flowId()).isEmpty()) {
                final IntegrationCreatedEvent created = creation.createIntegration(request);
                creationOutbox.saveCreationResponse(mapper.toCreationResponse(request.flowId(), created));
            }
        });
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
