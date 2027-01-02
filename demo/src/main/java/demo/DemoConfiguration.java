package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.collection.container.CollectionConfiguration;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxHelper;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxScheduler;
import demo.market.application.outbox.scheduler.notification.NotificationOutboxScheduler;
import demo.market.application.outbox.scheduler.replacement.ReplacementOutboxScheduler;
import demo.market.application.ports.input.service.ItemApplicationService;
import demo.market.application.ports.input.service.ProfitApplicationService;
import demo.market.container.MarketConfiguration;
import demo.notification.application.ports.output.message.publisher.DeliveryMessagePublisher;
import demo.notification.container.NotificationConfiguration;
import demo.outbox.OutboxScheduler;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxScheduler;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxScheduler;
import demo.replacement.application.ports.input.service.ReplacementApplicationService;
import demo.replacement.container.ReplacementConfiguration;

import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

public class DemoConfiguration {
    public DemoRuntime start(final Clock clock) {
        final MemoryMessageBus bus = new MemoryMessageBus();
        final List<ConfigurableApplicationContext> contexts = new ArrayList<>();
        try {
            final AnnotationConfigApplicationContext collection =
                    startContext(CollectionConfiguration.class, clock, bus, contexts);
            final AnnotationConfigApplicationContext replacement =
                    startContext(ReplacementConfiguration.class, clock, bus, contexts);
            final AnnotationConfigApplicationContext market =
                    startContext(MarketConfiguration.class, clock, bus, contexts);
            return new DemoRuntime(collection.getBean(CollectionApplicationService.class),
                    replacement.getBean(ReplacementApplicationService.class),
                    market.getBean(ItemApplicationService.class), market.getBean(ProfitApplicationService.class),
                    bus,
                    market.getBean(ComparisonOutboxHelper.class),
                    List.of(collection.getBean(OutboxScheduler.class),
                            replacement.getBean(MarketOutboxScheduler.class),
                            replacement.getBean(CollectionOutboxScheduler.class),
                            market.getBean(ReplacementOutboxScheduler.class),
                            market.getBean(ComparisonOutboxScheduler.class)),
                    market.getBean(NotificationOutboxScheduler.class),
                    List.copyOf(contexts));
        } catch (final RuntimeException | Error failure) {
            for (final ConfigurableApplicationContext context : contexts.reversed()) {
                context.close();
            }

            throw failure;
        }
    }

    static AnnotationConfigApplicationContext startNotification(
            final Clock clock, final MessageBus bus, final DeliveryMessagePublisher channel) {
        final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(DeliveryMessagePublisher.class, () -> channel);
        start(context, NotificationConfiguration.class, clock, bus);
        return context;
    }

    private static AnnotationConfigApplicationContext startContext(
            final Class<?> configuration, final Clock clock, final MessageBus bus,
            final List<ConfigurableApplicationContext> contexts) {
        final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        contexts.add(context);
        start(context, configuration, clock, bus);
        return context;
    }

    private static void start(
            final AnnotationConfigApplicationContext context, final Class<?> configuration,
            final Clock clock, final MessageBus bus) {
        context.registerBean(Clock.class, () -> clock);
        context.registerBean(MessageBus.class, () -> bus);
        context.register(configuration);
        context.refresh();
    }
}
