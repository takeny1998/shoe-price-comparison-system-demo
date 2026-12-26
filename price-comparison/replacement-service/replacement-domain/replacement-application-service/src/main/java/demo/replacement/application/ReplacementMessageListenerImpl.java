package demo.replacement.application;

import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainService;
import demo.replacement.domain.event.ReplacementCreatedEvent;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Validated
@RequiredArgsConstructor
public class ReplacementMessageListenerImpl implements ReplacementMessageListener {
    private final ReplacementRepository repository;
    private final ReplacementDomainService domain;
    private final ReplacementDataMapper mapper;
    private final MarketOutboxHelper market;
    private final ReplacementUpdateSaga update;
    private final ReplacementApprovalSaga approval;

    @Override
    @Transactional
    public void createReplacement(final CreationRequest request) {
        if (repository.findByFlowId(request.flowId()).isPresent()) {
            return;
        }
        final ReplacementCreatedEvent created = domain.createReplacement(mapper.toReplacement(request));
        repository.saveCreated(created.replacement(), request.flowId());
        market.saveUpdateOutboxMessage(mapper.toUpdate(created), request.flowId(), UUID.randomUUID(), created.createdAt());
    }

    @Override
    public void onUpdateCompleted(final UpdateResponse response) {
        update.process(response);
    }

    @Override
    public void onUpdateFailed(final UpdateResponse response) {
        update.rollback(response);
    }

    @Override
    public void onUpdateCancelled(final UpdateResponse response) {
        update.rollback(response);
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
