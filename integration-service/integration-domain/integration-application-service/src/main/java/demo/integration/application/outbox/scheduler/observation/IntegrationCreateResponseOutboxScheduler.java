package demo.integration.application.outbox.scheduler.observation;

import demo.integration.application.outbox.model.observation.CreationResponse;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.integration.application.ports.output.message.publisher.IntegrationCreateResponseMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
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
