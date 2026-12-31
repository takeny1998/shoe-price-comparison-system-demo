package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.collection.container.CollectionConfiguration;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxHelper;
import demo.market.application.ports.input.ProfitPublication;
import demo.market.application.ports.input.handler.query.ItemQueryHandler;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.market.container.MarketConfiguration;
import demo.outbox.OutboxScheduler;
import demo.replacement.application.ports.input.service.ReplacementApplicationService;
import demo.replacement.container.ReplacementConfiguration;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
                    market.getBean(ItemQueryHandler.class), market.getBean(ProfitQueryHandler.class),
                    market.getBean(ProfitPublication.class), bus,
                    market.getBean(ComparisonOutboxHelper.class),
                    List.of(collection.getBean("collectionReplacementOutbound", OutboxScheduler.class),
                            replacement.getBean("replacementMarketOutbound", OutboxScheduler.class),
                            replacement.getBean("replacementCollectionOutbound", OutboxScheduler.class),
                            market.getBean("marketUpdateOutbound", OutboxScheduler.class),
                            market.getBean("marketComparisonOutbound", OutboxScheduler.class)),
                    List.copyOf(contexts));
        } catch (final RuntimeException | Error failure) {
            for (final ConfigurableApplicationContext context : contexts.reversed()) {
                context.close();
            }

            throw failure;
        }
    }

    private static AnnotationConfigApplicationContext startContext(
            final Class<?> configuration, final Clock clock, final MessageBus bus,
            final List<ConfigurableApplicationContext> contexts) {
        final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        contexts.add(context);
        context.registerBean(Clock.class, () -> clock);
        context.registerBean(MessageBus.class, () -> bus);
        context.register(ValidationConfiguration.class, configuration);
        context.refresh();
        return context;
    }

    @Configuration(proxyBeanMethods = false)
    static class ValidationConfiguration {
        @Bean(destroyMethod = "close")
        ValidatorFactory validatorFactory() {
            return Validation.byDefaultProvider().configure()
                    .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
        }

        @Bean
        Validator validator(final ValidatorFactory factory) {
            return factory.getValidator();
        }
    }
}
