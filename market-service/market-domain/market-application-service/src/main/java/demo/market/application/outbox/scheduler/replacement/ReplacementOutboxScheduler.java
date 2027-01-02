package demo.market.application.outbox.scheduler.replacement;

import demo.market.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.market.application.ports.output.message.publisher.UpdateResponseMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class ReplacementOutboxScheduler implements OutboxScheduler {
    private final ReplacementOutboxHelper outboxHelper;

    private final UpdateResponseMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final ReplacementOutboxMessage response : outboxHelper.findByOutboxStatus(OutboxStatus.STARTED)) {
            publisher.publish(response, outboxHelper::updateOutboxStatus);
        }
    }
}
