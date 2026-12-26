package demo.opportunity.dataaccess.adapter;

import demo.opportunity.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.opportunity.application.ports.output.repository.ReplacementOutboxRepository;
import demo.opportunity.dataaccess.mapper.ReplacementOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ReplacementOutboxRepositoryImpl implements ReplacementOutboxRepository {
    private final OpportunityMemoryTransaction transaction;
    private final ReplacementOutboxDataAccessMapper mapper;

    @Override
    public Optional<ReplacementOutboxMessage> findResponse(final UUID sagaId, final String type) {
        return transaction.state().pendingResponses().findAll().stream()
                .filter(entity -> type.equals(entity.type()) && sagaId.equals(entity.sagaId()))
                .findFirst().map(mapper::toDomain);
    }

    @Override
    public void queueResponse(final ReplacementOutboxMessage response) {
        transaction.writableState().pendingResponses().queue(response.messageId(), mapper.toEntity(response));
    }

    @Override
    public void saveResponse(final ReplacementOutboxMessage response) {
        transaction.writableState().pendingResponses().save(response.messageId(), mapper.toEntity(response));
    }

    @Override
    public List<ReplacementOutboxMessage> findResponsesByOutboxStatus(final OutboxStatus status) {
        return transaction.state().pendingResponses().findByStatus(status).stream().map(mapper::toDomain).toList();
    }

    @Override
    public void updateResponseStatus(final UUID messageId, final OutboxStatus status) {
        transaction.writableState().pendingResponses().updateStatus(messageId, status);
    }
}
