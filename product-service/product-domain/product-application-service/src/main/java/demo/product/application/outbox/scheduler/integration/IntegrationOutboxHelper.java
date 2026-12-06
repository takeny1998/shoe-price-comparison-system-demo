package demo.product.application.outbox.scheduler.integration;

import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import demo.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxHelper {
    private final ProductOutboxDispatchRepository repository;

    public void updateOutboxMessage(final Transmission<?> message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }
}
