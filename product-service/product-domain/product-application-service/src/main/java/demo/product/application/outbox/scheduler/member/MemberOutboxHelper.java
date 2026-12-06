package demo.product.application.outbox.scheduler.member;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.ProfitResponse;
import demo.product.application.ports.output.repository.MemberOutboxRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberOutboxHelper {
    private final MemberOutboxRepository repository;

    public void updateOutboxMessage(final ProductOutboxMessage<?> message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }

    public void saveResponseOutboxMessage(final ProfitResponse payload) {
        repository.saveProfitResponse(new ProductOutboxMessage<>(UUID.randomUUID(), payload.flowId(), Optional.of(payload.sagaId()), payload));
    }

    public boolean replayProfitResponse(final UUID sagaId) {
        final Optional<ProductOutboxMessage<?>> response = repository.findProfitResponse(sagaId);
        response.ifPresent(repository::queue);
        return response.isPresent();
    }
}
