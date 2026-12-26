package demo;

import demo.common.messaging.MemoryMessageBus;
import demo.replacement.container.ReplacementConfiguration;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler;
import demo.opportunity.container.OpportunityConfiguration;
import demo.outbox.OutboxScheduler;
import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.collection.container.CollectionConfiguration;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.Clock;
import java.util.List;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@Import({CollectionConfiguration.class, ReplacementConfiguration.class, OpportunityConfiguration.class})
public class DemoConfiguration {

    public DemoRuntime start(final Clock clock) {
        final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(Clock.class, () -> clock);
        context.register(DemoConfiguration.class);
        context.refresh();
        return context.getBean(DemoRuntime.class);
    }

    @Bean(destroyMethod = "close")
    ValidatorFactory validatorFactory() {
        return Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
    }

    @Bean
    Validator validator(final ValidatorFactory factory) {
        return factory.getValidator();
    }

    @Bean
    MemoryMessageBus messageBus() {
        return new MemoryMessageBus();
    }

    @Bean(destroyMethod = "")
    DemoRuntime demoRuntime(final CollectionApplicationService collection,
                            final ProfitQueryHandler profits,
                            final MemoryMessageBus bus,
                            @Qualifier("collectionReplacementOutbound") final OutboxScheduler collectionReplacement,
                            @Qualifier("replacementMarketOutbound") final OutboxScheduler replacementRequests,
                            @Qualifier("replacementCollectionOutbound") final OutboxScheduler replacementResponses,
                            @Qualifier("opportunityContributionOutbound") final OutboxScheduler opportunityResponses,
                            final ConfigurableApplicationContext context) {
        return new DemoRuntime(collection, profits, bus,
                List.of(collectionReplacement, replacementRequests, replacementResponses, opportunityResponses), context);
    }
}
