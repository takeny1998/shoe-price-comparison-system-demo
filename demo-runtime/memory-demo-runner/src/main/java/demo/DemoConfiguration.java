package demo;

import demo.catalog.container.CatalogConfiguration;
import demo.common.messaging.MemoryMessageBus;
import demo.integration.container.IntegrationConfiguration;
import demo.integration.messaging.message.CreationResponseMessage;
import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.container.MemberConfiguration;
import demo.opportunity.container.OpportunityConfiguration;
import demo.product.container.ProductConfiguration;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.time.Clock;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DemoConfiguration {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory();

    public static DemoRuntime assemble(final Clock clock, final Predicate<DeliveryOutboxMessage> send,
                                       final Consumer<OpportunityOutboxMessage> receipts) {
        return assemble(clock, send, receipts, ignored -> {});
    }

    public static DemoRuntime assemble(final Clock clock, final Predicate<DeliveryOutboxMessage> send, final Consumer<OpportunityOutboxMessage> receipts,
                                       final Consumer<CreationResponseMessage> integrationResponses) {
        final MemoryMessageBus bus = new MemoryMessageBus();
        final CatalogConfiguration.Components catalog = CatalogConfiguration.assemble(clock, VALIDATION.getValidator(), bus);
        final ProductConfiguration.Components product = ProductConfiguration.assemble(clock, VALIDATION.getValidator(), bus);
        final IntegrationConfiguration.Components integration = IntegrationConfiguration.assemble(clock, VALIDATION.getValidator(), bus, integrationResponses);
        final OpportunityConfiguration.Components opportunity = OpportunityConfiguration.assemble(clock, VALIDATION.getValidator(), bus);
        final MemberConfiguration.Components member = MemberConfiguration.assemble(clock, VALIDATION.getValidator(), bus, send, receipts);

        return new DemoRuntime(catalog.application(), product.application(), integration.application(), opportunity.contributions(),
                opportunity.profits(), member.application(), member.notifications(), member.deliveries(), bus,
                member.registerRoute(), member.delivery(),
                List.of(catalog.outbox(), product.integrationOutbox(), product.memberOutbox(), integration.requests(), integration.responses(),
                        opportunity.responses(), opportunity.notifications(), member.calculations(), member.receipts()));
    }
}
