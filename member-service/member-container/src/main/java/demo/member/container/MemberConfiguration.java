package demo.member.container;

import demo.common.domain.valueobject.MemberId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.member.application.MemberApplicationServiceImpl;
import demo.member.application.NotificationMessageListenerImpl;
import demo.member.application.NotificationProfitCalculationRequestHelper;
import demo.member.application.NotificationQueryService;
import demo.member.application.outbox.scheduler.delivery.DeliveryOutboxHelper;
import demo.member.application.outbox.scheduler.delivery.DiscordDeliveryOutboxScheduler;
import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxScheduler;
import demo.member.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.member.application.outbox.scheduler.product.ProductOutboxScheduler;
import demo.member.application.saga.MemberProfitCalculationSaga;
import demo.member.dataaccess.adapter.DeliveryOutboxRepositoryImpl;
import demo.member.dataaccess.adapter.DeliveryTargetRepositoryImpl;
import demo.member.dataaccess.adapter.MemberMemoryTransaction;
import demo.member.dataaccess.adapter.MemberRepositoryImpl;
import demo.member.dataaccess.adapter.NotificationRepositoryImpl;
import demo.member.dataaccess.adapter.OpportunityOutboxRepositoryImpl;
import demo.member.dataaccess.adapter.ProductOutboxRepositoryImpl;
import demo.member.domain.MemberDomainServiceImpl;
import demo.member.domain.NotificationDomainServiceImpl;
import demo.member.messaging.ProfitNoticeRouter;
import demo.member.messaging.listener.memory.NotificationCreationRequestMemoryListener;
import demo.member.messaging.listener.memory.ProfitCalculationResponseMemoryListener;
import demo.member.messaging.message.DiscordDeliveryMessage;
import demo.member.messaging.message.OpportunityReceiptMessage;
import demo.member.messaging.publisher.memory.DiscordDeliveryMemoryPublisher;
import demo.member.messaging.publisher.memory.OpportunityResponseMemoryPublisher;
import demo.member.messaging.publisher.memory.ProfitCalculationRequestMemoryPublisher;
import jakarta.validation.Validator;
import java.time.Clock;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MemberConfiguration {

    @Bean
    MemberRepositoryImpl memberRepository() {
        return new MemberRepositoryImpl();
    }

    @Bean
    MemberMemoryTransaction memberTransaction() {
        return new MemberMemoryTransaction();
    }

    @Bean
    NotificationRepositoryImpl memberNotificationRepository(final MemberMemoryTransaction memberTransaction) {
        return new NotificationRepositoryImpl(memberTransaction);
    }

    @Bean
    ProductOutboxRepositoryImpl memberCalculations(final MemberMemoryTransaction memberTransaction) {
        return new ProductOutboxRepositoryImpl(memberTransaction);
    }

    @Bean
    OpportunityOutboxRepositoryImpl memberReceipts(final MemberMemoryTransaction memberTransaction) {
        return new OpportunityOutboxRepositoryImpl(memberTransaction);
    }

    @Bean
    DeliveryOutboxRepositoryImpl memberDeliveries(final MemberMemoryTransaction memberTransaction) {
        return new DeliveryOutboxRepositoryImpl(memberTransaction);
    }

    @Bean
    MemberDomainServiceImpl memberDomainServiceImpl(final Clock clock) {
        return new MemberDomainServiceImpl(clock);
    }

    @Bean
    MemberApplicationServiceImpl memberMembers(
            final MemberRepositoryImpl memberRepository,
            final MemberDomainServiceImpl memberDomainServiceImpl,
            final Validator validator) {
        return new MemberApplicationServiceImpl(memberRepository, memberDomainServiceImpl, validator);
    }

    @Bean
    Set<MemberId> memberDeliveryTargets() {
        return new HashSet<>();
    }

    @Bean
    ProductOutboxHelper memberCalculationHelper(final ProductOutboxRepositoryImpl memberCalculations) {
        return new ProductOutboxHelper(memberCalculations);
    }

    @Bean
    OpportunityOutboxHelper memberReceiptHelper(final OpportunityOutboxRepositoryImpl memberReceipts) {
        return new OpportunityOutboxHelper(memberReceipts);
    }

    @Bean
    DeliveryOutboxHelper memberDeliveryHelper(final DeliveryOutboxRepositoryImpl memberDeliveries) {
        return new DeliveryOutboxHelper(memberDeliveries);
    }

    @Bean
    NotificationDomainServiceImpl memberNotificationDomainServiceImpl(final Clock clock) {
        return new NotificationDomainServiceImpl(clock);
    }

    @Bean
    DeliveryTargetRepositoryImpl memberDeliveryTargetRepositoryImpl(@Qualifier("memberDeliveryTargets") final Set<MemberId> deliveryTargets) {
        return new DeliveryTargetRepositoryImpl(deliveryTargets);
    }

    @Bean
    MemberProfitCalculationSaga memberSaga(
            final MemberRepositoryImpl memberRepository,
            final NotificationRepositoryImpl notificationRepository,
            final ProductOutboxHelper memberCalculationHelper,
            final OpportunityOutboxHelper memberReceiptHelper,
            final DeliveryOutboxHelper memberDeliveryHelper,
            final MemberMemoryTransaction memberTransaction,
            final NotificationDomainServiceImpl notificationDomainServiceImpl,
            final DeliveryTargetRepositoryImpl deliveryTargetRepositoryImpl,
            final Validator validator) {
        return new MemberProfitCalculationSaga(
                memberRepository, notificationRepository, memberCalculationHelper, memberReceiptHelper,
                memberDeliveryHelper, memberTransaction, notificationDomainServiceImpl,
                deliveryTargetRepositoryImpl, validator);
    }

    @Bean
    NotificationProfitCalculationRequestHelper memberNotificationProfitCalculationRequestHelper(
            final MemberRepositoryImpl memberRepository,
            final ProductOutboxHelper memberCalculationHelper,
            final OpportunityOutboxHelper memberReceiptHelper,
            final MemberMemoryTransaction memberTransaction) {
        return new NotificationProfitCalculationRequestHelper(
                memberRepository, memberCalculationHelper, memberReceiptHelper, memberTransaction);
    }

    @Bean
    NotificationMessageListenerImpl memberNotifications(
            final NotificationProfitCalculationRequestHelper notificationProfitCalculationRequestHelper,
            final MemberProfitCalculationSaga memberSaga) {
        return new NotificationMessageListenerImpl(notificationProfitCalculationRequestHelper, memberSaga);
    }

    @Bean
    ProfitNoticeRouter memberInbound(final MessageBus bus) {
        return new ProfitNoticeRouter(bus::enqueue);
    }

    @Bean
    NotificationCreationRequestMemoryListener memberNotificationCreationListener(final NotificationMessageListenerImpl notifications) {
        return new NotificationCreationRequestMemoryListener(notifications);
    }

    @Bean
    ProfitCalculationResponseMemoryListener memberResponses(final NotificationMessageListenerImpl notifications) {
        return new ProfitCalculationResponseMemoryListener(notifications);
    }

    @Bean
    ProfitCalculationRequestMemoryPublisher memberProfitCalculationRequestMemoryPublisher(final MessageBus bus) {
        return new ProfitCalculationRequestMemoryPublisher(bus::enqueue);
    }

    @Bean
    ProductOutboxScheduler memberCalculationOutbound(
            final ProductOutboxHelper memberCalculationHelper,
            final ProfitCalculationRequestMemoryPublisher profitCalculationRequestMemoryPublisher) {
        return new ProductOutboxScheduler(
                memberCalculationHelper, profitCalculationRequestMemoryPublisher);
    }

    @Bean
    OpportunityResponseMemoryPublisher memberOpportunityResponseMemoryPublisher(@Qualifier("receiptSink") final Consumer<OpportunityReceiptMessage> receipts) {
        return new OpportunityResponseMemoryPublisher(receipts);
    }

    @Bean
    OpportunityOutboxScheduler memberReceiptOutbound(
            final OpportunityOutboxHelper memberReceiptHelper,
            final OpportunityResponseMemoryPublisher opportunityResponseMemoryPublisher) {
        return new OpportunityOutboxScheduler(memberReceiptHelper, opportunityResponseMemoryPublisher);
    }

    @Bean
    NotificationQueryService memberNotificationQueries(final NotificationRepositoryImpl notificationRepository) {
        return new NotificationQueryService(notificationRepository);
    }

    @Bean
    DiscordDeliveryMemoryPublisher memberDiscordDeliveryMemoryPublisher(@Qualifier("deliverySender") final Predicate<DiscordDeliveryMessage> send) {
        return new DiscordDeliveryMemoryPublisher(send);
    }

    @Bean
    DiscordDeliveryOutboxScheduler memberDelivery(
            final DeliveryOutboxHelper memberDeliveryHelper,
            final DiscordDeliveryMemoryPublisher discordDeliveryMemoryPublisher) {
        return new DiscordDeliveryOutboxScheduler(memberDeliveryHelper, discordDeliveryMemoryPublisher);
    }

    @Bean
    BiConsumer<MemberId, Boolean> memberRegisterRoute(
            final ProfitNoticeRouter memberInbound,
            @Qualifier("memberDeliveryTargets") final Set<MemberId> deliveryTargets) {
        return (id, available) -> {
            memberInbound.bind(id);
            if (available) {
                deliveryTargets.add(id);
            }
        };
    }

    @Bean
    SmartInitializingSingleton memberSubscriptions(
            final MessageBus bus,
            final ProfitNoticeRouter memberInbound,
            final NotificationCreationRequestMemoryListener notificationCreationListener,
            final ProfitCalculationResponseMemoryListener memberResponses) {
        return () -> {
            bus.subscribe(OpportunityMessages.ProfitNotice.class, memberInbound::routeProfit);
            bus.subscribe(NotificationCandidate.class, notificationCreationListener::receive);
            bus.subscribe(ProductMessages.ProfitCalculationResponse.class, memberResponses::receive);
        };
    }
}
