package demo.collection.application.outbox.scheduler.replacement;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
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
        outbox.findByTypeAndStatus(ReplacementOutboxMessage.REQUEST, OutboxStatus.STARTED).forEach(message ->
                requests.publish(message, outbox::updateOutboxMessage));
        outbox.findByTypeAndStatus(ReplacementOutboxMessage.APPROVAL_RESPONSE, OutboxStatus.STARTED).forEach(message ->
                approvals.publish(message, outbox::updateOutboxMessage));
        outbox.findByTypeAndStatus(ReplacementOutboxMessage.CANCELLATION_RESPONSE, OutboxStatus.STARTED).forEach(message ->
                approvals.publish(message, outbox::updateOutboxMessage));
    }
}
