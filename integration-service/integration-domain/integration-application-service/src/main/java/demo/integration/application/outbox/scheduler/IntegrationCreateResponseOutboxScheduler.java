package demo.integration.application.outbox.scheduler;

import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.outbox.OutboxStatus;
import demo.outbox.OutboxScheduler;
import demo.integration.application.ports.output.message.publisher.IntegrationCreateResponseMessagePublisher;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository.CreationResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationCreateResponseOutboxScheduler implements OutboxScheduler {
    private final ObservationOutboxHelper outbox;
    private final IntegrationCreateResponseMessagePublisher responsePublisher;

    @Override
    public void processOutboxMessage() {
        for (final CreationResponse response : outbox.findByOutboxStatus(OutboxStatus.STARTED)) {
            responsePublisher.publish(response, outbox::updateOutboxMessage);
        }
    }
}
