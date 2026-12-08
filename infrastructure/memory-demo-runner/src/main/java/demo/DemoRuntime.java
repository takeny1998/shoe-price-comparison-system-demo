package demo;

import demo.catalog.application.ports.input.service.CatalogApplicationService;
import demo.catalog.application.ports.input.service.CatalogApplicationService.InterpretationCommand;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.MemberId;
import demo.common.messaging.MemoryMessageBus;
import demo.integration.application.ports.input.service.IntegrationApplicationService;
import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.ports.input.handler.query.NotificationQueryHandler;
import demo.member.application.ports.input.service.MemberApplicationService;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.opportunity.application.ports.input.handler.query.ContributionQueryHandler;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionReceipt;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.context.ConfigurableApplicationContext;

@RequiredArgsConstructor
@Accessors(fluent = true)
public final class DemoRuntime implements AutoCloseable {
    @Getter
    private final CatalogApplicationService catalog;
    @Getter
    private final ProductApplicationService product;
    @Getter
    private final IntegrationApplicationService integrations;
    @Getter
    private final ContributionQueryHandler contributions;
    @Getter
    private final ProfitQueryHandler profits;
    @Getter
    private final MemberApplicationService members;
    @Getter
    private final NotificationQueryHandler notifications;
    @Getter
    private final DeliveryOutboxRepository deliveryOutbox;
    @Getter
    private final MemoryMessageBus bus;
    private final BiConsumer<MemberId, Boolean> registerRoute;
    private final OutboxScheduler delivery;
    private final List<OutboxScheduler> publishers;
    @Getter(AccessLevel.PACKAGE)
    private final ConfigurableApplicationContext context;

    @Override
    public void close() {
        context.close();
    }

    public void routeMember(final MemberId memberId, final boolean deliveryTargetAvailable) {
        registerRoute.accept(memberId, deliveryTargetAvailable);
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
        final List<DeliveryOutboxMessage> deliveries = deliveryOutbox.findDeliveriesByOutboxStatus(OutboxStatus.STARTED);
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
