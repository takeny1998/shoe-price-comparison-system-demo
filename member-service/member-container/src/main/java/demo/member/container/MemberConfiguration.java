package demo.member.container;

import demo.member.application.ports.input.service.MemberApplicationService;
import demo.common.domain.valueobject.MemberId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.member.application.MemberApplicationServiceImpl;
import demo.member.application.NotificationMessageListenerImpl;
import demo.member.application.NotificationProfitCalculationRequestHelper;
import demo.member.application.NotificationQueryService;
import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.application.outbox.scheduler.delivery.DeliveryOutboxHelper;
import demo.member.application.outbox.scheduler.delivery.DiscordDeliveryOutboxScheduler;
import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxScheduler;
import demo.member.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.member.application.ports.input.handler.query.NotificationQueryHandler;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.application.saga.MemberProfitCalculationSaga;
import demo.member.dataaccess.adapter.DeliveryOutboxRepositoryImpl;
import demo.member.dataaccess.adapter.DeliveryTargetRepositoryImpl;
import demo.member.dataaccess.adapter.MemberMemoryTransaction;
import demo.member.dataaccess.adapter.MemberRepositoryImpl;
import demo.member.dataaccess.adapter.NotificationRepositoryImpl;
import demo.member.dataaccess.adapter.OpportunityOutboxRepositoryImpl;
import demo.member.domain.MemberDomainServiceImpl;
import demo.member.domain.NotificationDomainServiceImpl;
import demo.member.messaging.ProfitNoticeRouter;
import demo.member.messaging.listener.memory.NotificationCreationRequestMemoryListener;
import demo.member.messaging.listener.memory.ProfitCalculationResponseMemoryListener;
import demo.member.messaging.publisher.memory.DiscordDeliveryMemoryPublisher;
import demo.member.messaging.publisher.memory.OpportunityResponseMemoryPublisher;
import demo.member.messaging.publisher.memory.ProfitCalculationRequestMemoryPublisher;
import demo.outbox.OutboxScheduler;
import jakarta.validation.Validator;
import java.time.Clock;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class MemberConfiguration {
    private MemberConfiguration() {}

    public static Components assemble(final Clock clock, final Validator validator, final MessageBus bus,
                                      final Predicate<DeliveryOutboxMessage> send, final Consumer<OpportunityOutboxMessage> receipts) {
        final MemberRepositoryImpl memberRepository = new MemberRepositoryImpl();
        final MemberMemoryTransaction memberTransaction = new MemberMemoryTransaction();
        final NotificationRepositoryImpl notificationRepository = new NotificationRepositoryImpl(memberTransaction);
        final demo.member.dataaccess.adapter.ProductOutboxRepositoryImpl memberCalculations = new demo.member.dataaccess.adapter.ProductOutboxRepositoryImpl(memberTransaction);
        final OpportunityOutboxRepositoryImpl memberReceipts = new OpportunityOutboxRepositoryImpl(memberTransaction);
        final DeliveryOutboxRepositoryImpl memberDeliveries = new DeliveryOutboxRepositoryImpl(memberTransaction);
        final MemberApplicationServiceImpl members = new MemberApplicationServiceImpl(memberRepository, new MemberDomainServiceImpl(clock), validator);
        final Set<MemberId> deliveryTargets = new HashSet<>();
        final ProductOutboxHelper memberCalculationHelper = new ProductOutboxHelper(memberCalculations);
        final OpportunityOutboxHelper memberReceiptHelper = new OpportunityOutboxHelper(memberReceipts);
        final DeliveryOutboxHelper memberDeliveryHelper = new DeliveryOutboxHelper(memberDeliveries);
        final MemberProfitCalculationSaga memberSaga = new MemberProfitCalculationSaga(memberRepository, notificationRepository, memberCalculationHelper,
                memberReceiptHelper, memberDeliveryHelper, memberTransaction, new NotificationDomainServiceImpl(clock), new DeliveryTargetRepositoryImpl(deliveryTargets), validator);
        final NotificationMessageListenerImpl notifications = new NotificationMessageListenerImpl(
                new NotificationProfitCalculationRequestHelper(memberRepository, memberCalculationHelper, memberReceiptHelper, memberTransaction), memberSaga);
        final ProfitNoticeRouter memberInbound = new ProfitNoticeRouter(bus::enqueue);
        final NotificationCreationRequestMemoryListener notificationCreationListener = new NotificationCreationRequestMemoryListener(notifications);
        final ProfitCalculationResponseMemoryListener memberResponses = new ProfitCalculationResponseMemoryListener(notifications);
        final demo.member.application.outbox.scheduler.product.ProductOutboxScheduler memberCalculationOutbound =
                new demo.member.application.outbox.scheduler.product.ProductOutboxScheduler(
                        memberCalculationHelper, new ProfitCalculationRequestMemoryPublisher(bus::enqueue));
        final OpportunityOutboxScheduler memberReceiptOutbound = new OpportunityOutboxScheduler(
                memberReceiptHelper, new OpportunityResponseMemoryPublisher(receipts));
        bus.subscribe(OpportunityMessages.ProfitNotice.class, memberInbound::routeProfit);
        bus.subscribe(NotificationCandidate.class, notificationCreationListener::receive);
        bus.subscribe(ProductMessages.ProfitCalculationResponse.class, memberResponses::receive);
        return new Components(members, new NotificationQueryService(notificationRepository), memberDeliveries,
                (id, available) -> {
                    memberInbound.bind(id);
                    if (available) {
                        deliveryTargets.add(id);
                    }
                }, new DiscordDeliveryOutboxScheduler(memberDeliveryHelper, new DiscordDeliveryMemoryPublisher(send)),
                memberCalculationOutbound, memberReceiptOutbound);
    }

    public record Components(MemberApplicationService application, NotificationQueryHandler notifications,
                             DeliveryOutboxRepository deliveries, BiConsumer<MemberId, Boolean> registerRoute,
                             OutboxScheduler delivery, OutboxScheduler calculations, OutboxScheduler receipts) {}
}
