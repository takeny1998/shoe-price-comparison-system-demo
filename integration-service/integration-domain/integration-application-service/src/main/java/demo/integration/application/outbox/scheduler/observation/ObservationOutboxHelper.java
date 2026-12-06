package demo.integration.application.outbox.scheduler.observation;

import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository.CreationResponse;
import demo.outbox.OutboxStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ObservationOutboxHelper {
    private final ObservationOutboxRepository repository;
    private final IntegrationOutboxDispatchRepository dispatch;

    public List<CreationResponse> findByOutboxStatus(final OutboxStatus status) {
        return repository.findCreationResponsesByOutboxStatus(status);
    }

    public void updateOutboxMessage(final CreationResponse message, final OutboxStatus status) {
        repository.updateCreationResponseStatus(message.messageId(), status);
    }
    public void updateOutboxMessage(final Transmission<?> message, final OutboxStatus status) {
        dispatch.updateOutboxStatus(message.messageId(), status);
    }
}
