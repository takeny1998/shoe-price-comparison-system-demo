package demo.product.application.outbox.scheduler.integration;

import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.IntegrationRequest;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.Type;
import demo.product.application.ports.output.message.publisher.IntegrationRequestMessagePublisher;
import demo.product.application.ports.output.message.publisher.ProductApprovalResponseMessagePublisher;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxScheduler implements OutboxScheduler {
    private final IntegrationOutboxHelper outbox;
    private final IntegrationRequestMessagePublisher requests;
    private final ProductApprovalResponseMessagePublisher approvals;

    @Override
    public void processOutboxMessage() {
        outbox.findByTypeAndStatus(Type.OBSERVATION_FLOW_NAME, OutboxStatus.STARTED).forEach(message ->
                requests.publish(message.withPayload(IntegrationRequest.class), outbox::updateOutboxMessage));
        outbox.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED).forEach(message ->
                approvals.publish(message.withPayload(ApprovalResponse.class), outbox::updateOutboxMessage));
    }
}
