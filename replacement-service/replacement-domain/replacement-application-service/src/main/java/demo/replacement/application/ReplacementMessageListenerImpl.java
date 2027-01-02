package demo.replacement.application;

import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainService;
import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.event.ReplacementCreatedEvent;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Optional;
import java.util.UUID;

@Validated
@RequiredArgsConstructor
@Service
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
        final Replacement incoming = mapper.toReplacement(request);
        final Optional<ReplacementId> previous = repository.findByFlowId(request.flowId());
        if (previous.isPresent()) {
            repository.getById(previous.get()).requireSameRequest(incoming);
            return;
        }

        final ReplacementCreatedEvent created = domain.createReplacement(incoming);
        repository.saveCreated(created.replacement(), request.flowId());
        market.saveUpdateOutboxMessage(
                mapper.toUpdate(created), request.flowId(), UUID.randomUUID(), created.createdAt());
    }

    @Override
    public void onUpdateResponse(final UpdateResponse response) {
        switch (response.status()) {
            case COMPLETED -> update.process(response);
            case FAILED, CANCELLED -> update.rollback(response);
        }
    }

    @Override
    public void onApprovalResponse(final ApprovalResponse response) {
        if (response.approved()) {
            approval.process(response);
        } else {
            approval.rollback(response);
        }
    }
}
