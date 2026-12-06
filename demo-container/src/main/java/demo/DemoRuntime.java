package demo;

import java.util.Optional;
import demo.common.domain.IntegrationId;
import demo.catalog.application.ports.input.CatalogApplicationService;
import demo.catalog.application.ports.input.CatalogApplicationService.InterpretationCommand;
import demo.common.domain.BindingText;
import demo.common.domain.MemberId;
import demo.common.messaging.MemoryMessageBus;
import demo.integration.application.ports.input.IntegrationApplicationService;
import demo.member.application.ports.input.MemberApplicationService;
import demo.member.application.ports.output.MemberDeliveryOutbox;
import demo.member.application.ports.input.NotificationQueryHandler;
import demo.member.messaging.MemberDeliveryPublisherAdapter;
import demo.member.messaging.MemberNotificationMessageAdapter;
import demo.opportunity.application.ports.input.ProfitQueryHandler;
import demo.opportunity.application.ports.input.ContributionQueryHandler;
import demo.product.application.ports.input.ProductApplicationService;
import demo.product.application.ports.input.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.ProductApplicationService.CollectionReceipt;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record DemoRuntime(CatalogApplicationService catalog, ProductApplicationService product,
                          IntegrationApplicationService integrations, ContributionQueryHandler contributions,
                          ProfitQueryHandler profits, MemberApplicationService members,
                          NotificationQueryHandler notifications, MemberDeliveryOutbox deliveryOutbox, MemoryMessageBus bus,
                          MemberNotificationMessageAdapter routes,
                          Set<MemberId> targets, MemberDeliveryPublisherAdapter delivery, List<Runnable> publishers) {
    public DemoRuntime {
        publishers = List.copyOf(publishers);
    }

    public Optional<Outcome> integrationOutcome(final IntegrationId integrationId) {
        return integrations.findById(integrationId)
                .map(integration -> new Outcome(integration.status().name(), integration.failures()));
    }

    public Optional<Outcome> notificationOutcome(final MemberId memberId, final UUID profitId) {
        return notifications.findNotification(memberId, profitId)
                .map(notification -> new Outcome(notification.status().name(), notification.failures()));
    }

    public record Outcome(String status, List<String> failureMessages) {
        public Outcome {
            failureMessages = List.copyOf(failureMessages);
        }
    }

    public void routeMember(final MemberId memberId, final boolean deliveryTargetAvailable) {
        routes.bind(memberId);
        if (deliveryTargetAvailable) {
            targets.add(memberId);
        }
    }

    public CollectionReceipt collect(final CollectionCommand command) {
        return product.collect(command);
    }

    public void interpret(final CollectionReceipt collected, final BindingText binding, final UUID flowId,
                          final Instant changedAt) {
        catalog.interpretObservation(new InterpretationCommand(
                flowId, collected.productId(), collected.observationId(), binding, changedAt));
    }

    public void publishOutboxes() {
        publishers.forEach(Runnable::run);
    }

    public void drainMessages() {
        do {
            publishOutboxes();
        } while (bus.dispatchNext());
    }
}
