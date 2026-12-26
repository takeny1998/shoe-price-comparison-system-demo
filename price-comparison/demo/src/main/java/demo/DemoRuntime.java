package demo;

import demo.common.messaging.MemoryMessageBus;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.outbox.OutboxScheduler;
import demo.collection.application.ports.input.service.CollectionApplicationService;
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

    public void drainMessages() {
        do {
            for (final OutboxScheduler publisher : publishers) {
                publisher.processOutboxMessage();
            }
        } while (bus.dispatchNext());
    }
}
