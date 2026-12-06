package demo.product.dataaccess.adapter;

import demo.product.application.ports.output.repository.MemberOutboxRepository;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ProfitResponse;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberOutboxRepositoryImpl implements MemberOutboxRepository {
    private final ProductMemoryTransaction transaction;

    @Override
    public Optional<Transmission<?>> findProfitResponse(final UUID sagaId) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state.profitResponses().get(sagaId));
        }
    }

    @Override
    public void saveProfitResponse(final ProfitResponse response) {
        synchronized (transaction) {
            final Transmission<?> transmission = new Transmission<>(UUID.randomUUID(), response.flowId(), Optional.of(response.sagaId()), response);
            transaction.state.profitResponses().put(response.sagaId(), transmission);
            queue(transmission);
        }
    }

    @Override
    public void queue(final Transmission<?> transmission) {
        synchronized (transaction) {
            transaction.state.pending().queue(transmission.messageId(), transmission);
        }
    }
}
