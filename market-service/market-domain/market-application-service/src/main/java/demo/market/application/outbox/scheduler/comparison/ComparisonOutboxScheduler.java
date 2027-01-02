package demo.market.application.outbox.scheduler.comparison;

import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener.ComparisonRequest;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class ComparisonOutboxScheduler implements OutboxScheduler {
    private static final System.Logger LOGGER = System.getLogger(ComparisonOutboxScheduler.class.getName());
    private final ComparisonOutboxHelper outbox;

    private final ComparisonMessageListener comparisons;

    @Override
    public void processOutboxMessage() {
        for (final ComparisonOutboxMessage message : outbox.findByOutboxStatus(OutboxStatus.STARTED)) {
            try {
                comparisons.compare(new ComparisonRequest(message.updateId()));
            } catch (final RuntimeException failure) {
                LOGGER.log(System.Logger.Level.ERROR, "비교 실행 실패. 변경 ID=" + message.updateId(), failure);
                outbox.recordFailure(message.updateId());
            }
        }
    }
}
