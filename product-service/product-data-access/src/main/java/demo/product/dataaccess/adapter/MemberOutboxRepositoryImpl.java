package demo.product.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.member.MemberOutboxMessage;
import demo.product.application.ports.output.repository.MemberOutboxRepository;
import demo.product.dataaccess.mapper.MemberOutboxDataAccessMapper;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberOutboxRepositoryImpl implements MemberOutboxRepository {
    private final ProductMemoryTransaction transaction;
    private final MemberOutboxDataAccessMapper mapper = new MemberOutboxDataAccessMapper();

    @Override
    public Optional<MemberOutboxMessage> findProfitResponse(final UUID sagaId) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().profitResponses().get(sagaId)).map(mapper::toDomain);
        }
    }

    @Override
    public void saveProfitResponse(final MemberOutboxMessage transmission) {
        synchronized (transaction) {
            transaction.state().profitResponses().put(transmission.payload().sagaId(), mapper.toSnapshot(transmission));
            queue(transmission);
        }
    }

    @Override
    public void queue(final MemberOutboxMessage transmission) {
        synchronized (transaction) {
            transaction.state().memberPending().queue(transmission.messageId(), mapper.toSnapshot(transmission));
        }
    }

    @Override
    public List<MemberOutboxMessage> findByStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().memberPending().findByStatus(status).stream()
                    .filter(snapshot -> snapshot.type().equals(MemberOutboxMessage.MEMBER_PROFIT_CALCULATION_SAGA_NAME))
                    .map(mapper::toDomain)
                    .toList();
        }
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().memberPending().updateStatus(messageId, status);
        }
    }
}
