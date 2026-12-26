package demo.replacement.application;

import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainService;
import demo.replacement.domain.event.ReplacementEvent;
import demo.replacement.domain.event.ReplacementCreatedEvent;
import demo.replacement.domain.exception.ReplacementDomainException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ReplacementMessageListenerImpl implements ReplacementMessageListener {
    private final ReplacementRepository repository;
    private final ReplacementDomainService domain;
    private final ReplacementDataMapper mapper;
    private final MarketOutboxHelper market;
    private final ReplacementUpdateSaga update;
    private final ReplacementApprovalSaga approval;
    private final Validator validator;

    @Override
    @Transactional
    public void createReplacement(final CreationRequest request) {
        final Set<ConstraintViolation<CreationRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        if (repository.findByFlowId(request.flowId()).isPresent()) {
            return;
        }
        final ReplacementEvent event = domain.createReplacement(mapper.toReplacement(request));
        if (!(event instanceof ReplacementCreatedEvent created)) {
            throw new ReplacementDomainException(String.join(", ", event.failureMessages()));
        }
        repository.saveCreated(created.replacement(), request.flowId());
        market.saveUpdateOutboxMessage(mapper.toUpdate(created), request.flowId(), UUID.randomUUID(), created.createdAt());
    }

    @Override
    public void onUpdateCompleted(final UpdateResponse response) {
        validateUpdateResponse(response);
        update.process(response);
    }

    @Override
    public void onUpdateFailed(final UpdateResponse response) {
        validateUpdateResponse(response);
        update.rollback(response);
    }

    @Override
    public void onUpdateCancelled(final UpdateResponse response) {
        validateUpdateResponse(response);
        update.rollback(response);
    }

    private void validateUpdateResponse(final UpdateResponse response) {
        final Set<ConstraintViolation<UpdateResponse>> violations = validator.validate(response);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    @Override
    public void onReplacementApproved(final ApprovalResponse response) {
        approval.process(response);
    }

    @Override
    public void onReplacementFailed(final ApprovalResponse response) {
        approval.rollback(response);
    }
}
