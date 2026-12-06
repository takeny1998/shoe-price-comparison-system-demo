package demo.product.dataaccess.adapter;

import demo.product.application.ports.output.repository.IntegrationOutboxRepository;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ApprovalResponse;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.IntegrationRequest;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import demo.product.dataaccess.adapter.ProductMemoryTransaction.ApprovalKey;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxRepositoryImpl implements IntegrationOutboxRepository {
    private final ProductMemoryTransaction transaction;

    @Override
    public void saveIntegrationRequest(final IntegrationRequest request) {
        synchronized (transaction) {
            queue(new Transmission<>(UUID.randomUUID(), request.flowId(), Optional.empty(), request));
        }
    }

    @Override
    public Optional<Transmission<?>> findApprovalResponse(final UUID sagaId, final boolean cancellation) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state.approvalResponses().get(new ApprovalKey(sagaId, cancellation)));
        }
    }

    @Override
    public void saveApprovalResponse(final ApprovalResponse response) {
        synchronized (transaction) {
            final Transmission<?> transmission = new Transmission<>(UUID.randomUUID(), response.flowId(), Optional.of(response.sagaId()), response);
            transaction.state.approvalResponses().put(new ApprovalKey(response.sagaId(), response.cancellation()), transmission);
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
