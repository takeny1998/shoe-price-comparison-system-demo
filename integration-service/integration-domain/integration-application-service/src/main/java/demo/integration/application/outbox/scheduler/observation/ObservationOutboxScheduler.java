package demo.integration.application.outbox.scheduler.observation;

import demo.integration.application.outbox.model.observation.IntegrationCreatedPayload;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Approval;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Release;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Type;
import demo.integration.application.ports.output.message.publisher.IntegrationCreateResponseMessagePublisher;
import demo.integration.application.ports.output.message.publisher.ProductApprovalRequestMessagePublisher;
import demo.integration.application.ports.output.message.publisher.ProfitReleaseRequestMessagePublisher;
import demo.outbox.OutboxScheduler;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ObservationOutboxScheduler implements OutboxScheduler {
    private final ObservationOutboxHelper outbox;
    private final ProductApprovalRequestMessagePublisher approvals;
    private final IntegrationCreateResponseMessagePublisher responses;
    private final ProfitReleaseRequestMessagePublisher releases;

    @Override
    public void processOutboxMessage() {
        outbox.findReady(Type.INTEGRATION_SAGA_NAME).forEach(message ->
                approvals.publish(message.withPayload(Approval.class), outbox::updateOutboxMessage));
        outbox.findReady(Type.OBSERVATION_FLOW_NAME).forEach(message ->
                responses.publish(message.withPayload(IntegrationCreatedPayload.class), outbox::updateOutboxMessage));
        outbox.findReady(Type.PROFIT_RELEASE_FLOW_NAME).forEach(message ->
                releases.publish(message.withPayload(Release.class), outbox::updateOutboxMessage));
    }
}
