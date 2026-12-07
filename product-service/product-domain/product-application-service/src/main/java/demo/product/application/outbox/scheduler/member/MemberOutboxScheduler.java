package demo.product.application.outbox.scheduler.member;

import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import demo.product.application.ports.output.message.publisher.ProductProfitCalculationResponseMessagePublisher;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberOutboxScheduler implements OutboxScheduler {
    private final MemberOutboxHelper outbox;
    private final ProductProfitCalculationResponseMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        outbox.findByStatus(OutboxStatus.STARTED).forEach(message -> publisher.publish(message, outbox::updateOutboxMessage));
    }
}
