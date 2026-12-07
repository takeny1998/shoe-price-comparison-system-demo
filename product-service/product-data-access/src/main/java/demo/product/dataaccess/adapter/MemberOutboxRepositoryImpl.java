package demo.product.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.ProfitResponse;
import demo.product.application.ports.output.repository.MemberOutboxRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberOutboxRepositoryImpl implements MemberOutboxRepository {
    private final ProductMemoryTransaction transaction;

    @Override
    public Optional<ProductOutboxMessage<?>> findProfitResponse(final UUID sagaId) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().profitResponses().get(sagaId));
        }
    }

    @Override
    public void saveProfitResponse(final ProductOutboxMessage<ProfitResponse> transmission) {
        synchronized (transaction) {
            transaction.state().profitResponses().put(transmission.payload().sagaId(), transmission);
            queue(transmission);
        }
    }

    @Override
    public void queue(final ProductOutboxMessage<?> transmission) {
        synchronized (transaction) {
            transaction.state().pending().queue(transmission.messageId(), transmission);
        }
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().pending().updateStatus(messageId, status);
        }
    }
}
