package demo;

import demo.catalog.application.ports.input.service.CatalogApplicationService;
import demo.catalog.application.ports.input.service.CatalogApplicationService.InterpretationCommand;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.MemberId;
import demo.common.messaging.MemoryMessageBus;
import demo.integration.application.ports.input.service.IntegrationApplicationService;
import demo.member.application.outbox.model.delivery.Delivery;
import demo.member.application.outbox.scheduler.delivery.DiscordDeliveryOutboxScheduler;
import demo.member.application.ports.input.handler.query.NotificationQueryHandler;
import demo.member.application.ports.input.service.MemberApplicationService;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.messaging.ProfitNoticeRouter;
import demo.opportunity.application.ports.input.handler.query.ContributionQueryHandler;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionReceipt;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public record DemoRuntime(CatalogApplicationService catalog, ProductApplicationService product,
                          IntegrationApplicationService integrations, ContributionQueryHandler contributions,
                          ProfitQueryHandler profits, MemberApplicationService members,
                          NotificationQueryHandler notifications, DeliveryOutboxRepository deliveryOutbox, MemoryMessageBus bus,
                          ProfitNoticeRouter routes,
                          Set<MemberId> targets, DiscordDeliveryOutboxScheduler delivery, List<OutboxScheduler> publishers) {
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

    public int deliverPending() {
        final List<Delivery> deliveries = deliveryOutbox.findDeliveriesByOutboxStatus(OutboxStatus.STARTED);
        delivery.processOutboxMessage();
        return (int) deliveries.stream().filter(message -> deliveryOutbox.deliveryCompleted(message.messageId())).count();
    }

    public void publishOutboxes() {
        publishers.forEach(OutboxScheduler::processOutboxMessage);
    }

    public void drainMessages() {
        do {
            publishOutboxes();
        } while (bus.dispatchNext());
    }
}
