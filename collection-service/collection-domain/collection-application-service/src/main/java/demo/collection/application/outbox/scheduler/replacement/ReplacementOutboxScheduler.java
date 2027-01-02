package demo.collection.application.outbox.scheduler.replacement;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.ports.output.message.publisher.ReplacementApprovalResponseMessagePublisher;
import demo.collection.application.ports.output.message.publisher.ReplacementRequestMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class ReplacementOutboxScheduler implements OutboxScheduler {
    private final ReplacementOutboxHelper outbox;

    private final ReplacementRequestMessagePublisher requests;

    private final ReplacementApprovalResponseMessagePublisher approvals;

    @Override
    public void processOutboxMessage() {
        for (final ReplacementOutboxMessage message : outbox.findByTypeAndStatus(
                ReplacementOutboxMessage.REQUEST, OutboxStatus.STARTED)) {
            requests.publish(message, outbox::updateOutboxStatus);
        }

        for (final ReplacementOutboxMessage message : outbox.findByTypeAndStatus(
                ReplacementOutboxMessage.APPROVAL_RESPONSE, OutboxStatus.STARTED)) {
            approvals.publish(message, outbox::updateOutboxStatus);
        }

        for (final ReplacementOutboxMessage message : outbox.findByTypeAndStatus(
                ReplacementOutboxMessage.CANCELLATION_RESPONSE, OutboxStatus.STARTED)) {
            approvals.publish(message, outbox::updateOutboxStatus);
        }
    }
}
