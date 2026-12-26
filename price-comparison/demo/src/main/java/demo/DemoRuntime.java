package demo;

import demo.common.messaging.MemoryMessageBus;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler;
import demo.outbox.OutboxScheduler;
import demo.product.application.ports.input.message.listener.ProductMessageListener;
import demo.product.application.ports.input.service.ProductApplicationService;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.context.ConfigurableApplicationContext;

@RequiredArgsConstructor
@Accessors(fluent = true)
public final class DemoRuntime implements AutoCloseable {
    @Getter
    private final ProductApplicationService product;
    @Getter
    private final ProductMessageListener productMessages;
    @Getter
    private final ProfitQueryHandler profits;
    @Getter
    private final MemoryMessageBus bus;
    private final List<OutboxScheduler> publishers;
    private final ConfigurableApplicationContext context;

    @Override
    public void close() {
        context.close();
    }

    public void drainMessages() {
        do {
            for (final OutboxScheduler publisher : publishers) {
                publisher.processOutboxMessage();
            }
        } while (bus.dispatchNext());
    }
}
