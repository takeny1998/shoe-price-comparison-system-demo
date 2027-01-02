package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.common.messaging.MarketMessages.ProfitFound;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MemoryMessageBus.FailedMessage;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxHelper;
import demo.market.application.ports.input.service.ItemApplicationService;
import demo.market.application.ports.input.service.ProfitApplicationService;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import demo.replacement.application.ports.input.service.ReplacementApplicationService;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import org.springframework.context.ConfigurableApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Accessors(fluent = true)
public final class DemoRuntime implements AutoCloseable {
    @Getter
    private final CollectionApplicationService collection;

    @Getter
    private final ReplacementApplicationService replacements;

    @Getter
    private final ItemApplicationService items;

    @Getter
    private final ProfitApplicationService profits;

    @Getter
    private final MemoryMessageBus bus;

    @Getter(AccessLevel.PACKAGE)
    private final ComparisonOutboxHelper comparisonOutbox;

    private final List<OutboxScheduler> publishers;

    private final OutboxScheduler profitPublisher;

    private final List<ConfigurableApplicationContext> contexts;

    private final List<Object> delivered = new ArrayList<>();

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
            dispatch(message);
            if (!bus.failed().isEmpty()) throw bus.failed().getFirst().cause();
        }
    }

    void dispatch(MessageEnvelope<?> message) {
        delivered.add(message.payload());
        bus.dispatch(message);
    }

    /** 지금까지 전달한 메시지를 순서대로 돌려주고 비운다. */
    List<Object> takeDelivered() {
        List<Object> taken = List.copyOf(delivered);
        delivered.clear();
        return taken;
    }

    /** 찾은 수익을 회원별 알림에 보낸다. 시연에서 계산을 시작하는 때를 고를 수 있게 다른 메시지와 따로 보낸다. */
    List<ProfitFound> deliverProfits() {
        int before = delivered.size();
        profitPublisher.processOutboxMessage();
        drainMessages();
        return delivered.stream().skip(before)
                .filter(ProfitFound.class::isInstance).map(ProfitFound.class::cast).toList();
    }

    private void publishPending() {
        for (final OutboxScheduler publisher : publishers) {
            publisher.processOutboxMessage();
        }
    }

    public void drainMessages() {
        Optional<MessageEnvelope<?>> next;
        do {
            publishPending();
            next = bus.poll();
            next.ifPresent(this::dispatch);
        } while (next.isPresent());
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
