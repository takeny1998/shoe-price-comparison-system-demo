package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MemoryMessageBus.FailedMessage;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxHelper;
import demo.market.application.ports.input.ProfitPublication;
import demo.market.application.ports.input.handler.query.ItemQueryHandler;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import demo.replacement.application.ports.input.service.ReplacementApplicationService;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;

@RequiredArgsConstructor
@Accessors(fluent = true)
public final class DemoRuntime implements AutoCloseable {
    @Getter
    private final CollectionApplicationService collection;

    @Getter
    private final ReplacementApplicationService replacements;

    @Getter
    private final ItemQueryHandler items;

    @Getter
    private final ProfitQueryHandler profits;

    @Getter
    private final ProfitPublication publication;

    @Getter
    private final MemoryMessageBus bus;

    @Getter(AccessLevel.PACKAGE)
    private final ComparisonOutboxHelper comparisonOutbox;

    private final List<OutboxScheduler> publishers;

    private final List<ConfigurableApplicationContext> contexts;

    @Override
    public void close() {
        for (final ConfigurableApplicationContext context : contexts.reversed()) {
            context.close();
        }
    }

    MessageEnvelope<?> holdNext(Class<?> payloadType) {
        while (true) {
            publishPending();
            MessageEnvelope<?> message = bus.poll()
                    .orElseThrow();
            if (payloadType.isInstance(message.payload())) return message;
            bus.dispatch(message);
            if (!bus.failed().isEmpty()) throw bus.failed().getFirst().cause();
        }
    }

    private void publishPending() {
        for (final OutboxScheduler publisher : publishers) {
            publisher.processOutboxMessage();
        }
    }

    public void drainMessages() {
        do {
            publishPending();
        } while (bus.dispatchNext());
        List<FailedMessage> failures = bus.failed();
        if (!failures.isEmpty()) {
            throw failures.getFirst().cause();
        }

        List<ComparisonOutboxMessage> failedComparisons = comparisonOutbox.findByOutboxStatus(OutboxStatus.FAILED);
        if (!failedComparisons.isEmpty()) {
            throw new IllegalStateException("가격은 확정됐지만 차액 비교에 실패했습니다. 변경 ID="
                    + failedComparisons.getFirst().updateId().value());
        }
    }
}
