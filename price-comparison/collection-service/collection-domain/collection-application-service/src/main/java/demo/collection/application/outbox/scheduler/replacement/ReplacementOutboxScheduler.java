package demo.collection.application.outbox.scheduler.replacement;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ProductReplacementEventPayload;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.Type;
import demo.collection.application.ports.output.message.publisher.ReplacementRequestMessagePublisher;
import demo.collection.application.ports.output.message.publisher.ReplacementApprovalResponseMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ReplacementOutboxScheduler implements OutboxScheduler {
    private final ReplacementOutboxHelper outbox;
    private final ReplacementRequestMessagePublisher requests;
    private final ReplacementApprovalResponseMessagePublisher approvals;

    @Override
    public void processOutboxMessage() {
        outbox.findByTypeAndStatus(Type.COLLECTION_FLOW_NAME, OutboxStatus.STARTED).forEach(message ->
                requests.publish(message.withPayload(ProductReplacementEventPayload.class), outbox::updateOutboxMessage));
        outbox.findByTypeAndStatus(Type.REPLACEMENT_SAGA_NAME, OutboxStatus.STARTED).forEach(message ->
                approvals.publish(message.withPayload(ApprovalResponse.class), outbox::updateOutboxMessage));
    }
}
