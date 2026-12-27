package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.handler.query.ItemQueryHandler;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.outbox.OutboxScheduler;
import demo.replacement.application.ports.input.service.ReplacementApplicationService;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.context.ConfigurableApplicationContext;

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
    private final MemoryMessageBus bus;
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
            var message = bus.poll().orElseThrow();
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
    }
}
