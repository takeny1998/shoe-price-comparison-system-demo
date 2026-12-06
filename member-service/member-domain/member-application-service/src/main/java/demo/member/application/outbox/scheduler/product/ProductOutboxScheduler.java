package demo.member.application.outbox.scheduler.product;

import demo.member.application.outbox.model.product.CalculationRequest;
import demo.member.application.ports.output.message.publisher.ProfitCalculationRequestMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxScheduler implements OutboxScheduler {
    private final ProductOutboxHelper outboxHelper;
    private final ProfitCalculationRequestMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final CalculationRequest request : outboxHelper.findByOutboxStatus(OutboxStatus.STARTED)) {
            publisher.publish(request, outboxHelper::updateOutboxMessage);
        }
    }
}
