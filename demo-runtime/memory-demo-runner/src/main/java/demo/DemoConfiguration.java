package demo;

import demo.catalog.application.ports.input.service.CatalogApplicationService;
import demo.catalog.container.CatalogConfiguration;
import demo.common.domain.valueobject.MemberId;
import demo.common.messaging.MemoryMessageBus;
import demo.integration.application.ports.input.service.IntegrationApplicationService;
import demo.integration.container.IntegrationConfiguration;
import demo.integration.messaging.message.CreationResponseMessage;
import demo.member.application.ports.input.handler.query.NotificationQueryHandler;
import demo.member.application.ports.input.service.MemberApplicationService;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.container.MemberConfiguration;
import demo.member.messaging.message.DiscordDeliveryMessage;
import demo.member.messaging.message.OpportunityReceiptMessage;
import demo.opportunity.application.ports.input.handler.query.ContributionQueryHandler;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler;
import demo.opportunity.container.OpportunityConfiguration;
import demo.outbox.OutboxScheduler;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.container.ProductConfiguration;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.Clock;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@Import({CatalogConfiguration.class, ProductConfiguration.class, IntegrationConfiguration.class,
        OpportunityConfiguration.class, MemberConfiguration.class})
public class DemoConfiguration {
    public static DemoRuntime start(final Clock clock, final Predicate<DiscordDeliveryMessage> send,
                                    final Consumer<OpportunityReceiptMessage> receipts) {
        return start(clock, send, receipts, ignored -> {});
    }

    public static DemoRuntime start(final Clock clock, final Predicate<DiscordDeliveryMessage> send,
                                    final Consumer<OpportunityReceiptMessage> receipts,
                                    final Consumer<CreationResponseMessage> integrationResponses) {
        final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(Clock.class, () -> clock);
        context.getBeanFactory().registerSingleton("deliverySender", send);
        context.getBeanFactory().registerSingleton("receiptSink", receipts);
        context.getBeanFactory().registerSingleton("integrationResponseSink", integrationResponses);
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
    DemoRuntime demoRuntime(final CatalogApplicationService catalog, final ProductApplicationService product,
                            final IntegrationApplicationService integrations, final ContributionQueryHandler contributions,
                            final ProfitQueryHandler profits, final MemberApplicationService members,
                            final NotificationQueryHandler notifications, final DeliveryOutboxRepository deliveryOutbox,
                            final MemoryMessageBus bus, final BiConsumer<MemberId, Boolean> registerRoute,
                            @Qualifier("memberDelivery") final OutboxScheduler delivery,
                            @Qualifier("catalogInterpretation") final OutboxScheduler catalogOutbox,
                            @Qualifier("productIntegrationOutbound") final OutboxScheduler productIntegration,
                            @Qualifier("productMemberOutbound") final OutboxScheduler productMember,
                            @Qualifier("integrationOutbound") final OutboxScheduler integrationRequests,
                            @Qualifier("integrationResponsesPublisher") final OutboxScheduler integrationResponses,
                            @Qualifier("opportunityContributionOutbound") final OutboxScheduler opportunityResponses,
                            @Qualifier("opportunityNotificationOutbound") final OutboxScheduler opportunityNotifications,
                            @Qualifier("memberCalculationOutbound") final OutboxScheduler memberCalculations,
                            @Qualifier("memberReceiptOutbound") final OutboxScheduler memberReceipts,
                            final ConfigurableApplicationContext context) {
        return new DemoRuntime(catalog, product, integrations, contributions, profits, members, notifications, deliveryOutbox,
                bus, registerRoute, delivery,
                List.of(catalogOutbox, productIntegration, productMember, integrationRequests, integrationResponses,
                        opportunityResponses, opportunityNotifications, memberCalculations, memberReceipts), context);
    }
}
