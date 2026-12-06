package demo.integration.application.outbox.scheduler;

import demo.integration.application.ports.output.message.publisher.IntegrationCreateResponseMessagePublisher;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository.CreationResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationCreateResponseOutboxScheduler {
    private final ObservationOutboxRepository outbox;
    private final IntegrationCreateResponseMessagePublisher responsePublisher;

    public void publishPending() {
        for (final CreationResponse response : outbox.pendingCreationResponses()) {
            responsePublisher.publish(response);
            outbox.markCreationResponsePublished(response.messageId());
        }
    }
}
