package demo.member.container;

import demo.transaction.memory.MemoryTransactionConfiguration;
import demo.transaction.memory.MemoryTransactionManager;
import demo.transaction.memory.TransactionAdvisors;
import demo.common.domain.valueobject.MemberId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.member.application.MemberApplicationServiceImpl;
import demo.member.application.NotificationMessageListenerImpl;
import demo.member.application.NotificationProfitCalculationRequestHelper;
import demo.member.application.NotificationQueryService;
import demo.member.application.mapper.MemberDataMapper;
import demo.member.application.mapper.NotificationDataMapper;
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
import demo.member.dataaccess.mapper.DeliveryOutboxDataAccessMapper;
import demo.member.dataaccess.mapper.MemberDataAccessMapper;
import demo.member.dataaccess.mapper.NotificationDataAccessMapper;
import demo.member.dataaccess.mapper.OpportunityOutboxDataAccessMapper;
import demo.member.dataaccess.mapper.ProductOutboxDataAccessMapper;
import demo.member.domain.MemberDomainServiceImpl;
import demo.member.domain.NotificationDomainServiceImpl;
import demo.member.messaging.ProfitNoticeRouter;
import demo.member.messaging.listener.memory.NotificationCreationRequestMemoryListener;
import demo.member.messaging.listener.memory.ProfitCalculationResponseMemoryListener;
import demo.member.messaging.mapper.NotificationMessagingDataMapper;
import demo.member.messaging.mapper.ProductProfitCalculationMessagingDataMapper;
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
import org.springframework.context.annotation.Import;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.interceptor.BeanFactoryTransactionAttributeSourceAdvisor;

@Configuration(proxyBeanMethods = false)
@Import(MemoryTransactionConfiguration.class)
public class MemberConfiguration {

    @Bean
    TransactionManager memberTransactionManager(final MemberMemoryTransaction memberTransaction) {
        return new MemoryTransactionManager(memberTransaction);
    }

    @Bean
    BeanFactoryTransactionAttributeSourceAdvisor memberTransactionAdvisor(
            @Qualifier("memberTransactionManager") final TransactionManager manager, final TransactionAdvisors advisors) {
        return advisors.constructAdvisor(manager,
                DeliveryOutboxHelper.class,
                MemberApplicationServiceImpl.class,
                MemberProfitCalculationSaga.class,
                NotificationProfitCalculationRequestHelper.class,
                NotificationQueryService.class,
                OpportunityOutboxHelper.class,
                ProductOutboxHelper.class);
    }

    @Bean
    MemberRepositoryImpl memberRepository(final MemberMemoryTransaction memberTransaction,
                                          final MemberDataAccessMapper memberDataAccessMapper) {
        return new MemberRepositoryImpl(memberTransaction, memberDataAccessMapper);
    }

    @Bean
    MemberMemoryTransaction memberTransaction() {
        return new MemberMemoryTransaction();
    }

    @Bean
    NotificationRepositoryImpl memberNotificationRepository(
            final MemberMemoryTransaction memberTransaction,
            final NotificationDataAccessMapper notificationDataAccessMapper) {
        return new NotificationRepositoryImpl(memberTransaction, notificationDataAccessMapper);
    }

    @Bean
    ProductOutboxRepositoryImpl memberCalculations(
            final MemberMemoryTransaction memberTransaction,
            final ProductOutboxDataAccessMapper productOutboxDataAccessMapper) {
        return new ProductOutboxRepositoryImpl(memberTransaction, productOutboxDataAccessMapper);
    }

    @Bean
    OpportunityOutboxRepositoryImpl memberReceipts(
            final MemberMemoryTransaction memberTransaction,
            final OpportunityOutboxDataAccessMapper opportunityOutboxDataAccessMapper) {
        return new OpportunityOutboxRepositoryImpl(memberTransaction, opportunityOutboxDataAccessMapper);
    }

    @Bean
    DeliveryOutboxRepositoryImpl memberDeliveries(
            final MemberMemoryTransaction memberTransaction,
            final DeliveryOutboxDataAccessMapper deliveryOutboxDataAccessMapper) {
        return new DeliveryOutboxRepositoryImpl(memberTransaction, deliveryOutboxDataAccessMapper);
    }

    @Bean
    MemberDomainServiceImpl memberDomainServiceImpl(final Clock clock) {
        return new MemberDomainServiceImpl(clock);
    }

    @Bean
    MemberApplicationServiceImpl memberMembers(
            final MemberRepositoryImpl memberRepository,
            final MemberDomainServiceImpl memberDomainServiceImpl,
            final Validator validator,
            final MemberDataMapper memberDataMapper) {
        return new MemberApplicationServiceImpl(memberRepository, memberDomainServiceImpl, validator, memberDataMapper);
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
            final NotificationDomainServiceImpl notificationDomainServiceImpl,
            final DeliveryTargetRepositoryImpl deliveryTargetRepositoryImpl,
            final Validator validator,
            final NotificationDataMapper notificationDataMapper) {
        return new MemberProfitCalculationSaga(
                memberRepository, notificationRepository, memberCalculationHelper, memberReceiptHelper,
                memberDeliveryHelper, notificationDomainServiceImpl,
                deliveryTargetRepositoryImpl, validator, notificationDataMapper);
    }

    @Bean
    NotificationProfitCalculationRequestHelper memberNotificationProfitCalculationRequestHelper(
            final MemberRepositoryImpl memberRepository,
            final ProductOutboxHelper memberCalculationHelper,
            final OpportunityOutboxHelper memberReceiptHelper,
            final NotificationDataMapper notificationDataMapper) {
        return new NotificationProfitCalculationRequestHelper(
                memberRepository, memberCalculationHelper, memberReceiptHelper, notificationDataMapper);
    }

    @Bean
    NotificationMessageListenerImpl memberNotifications(
            final NotificationProfitCalculationRequestHelper notificationProfitCalculationRequestHelper,
            final MemberProfitCalculationSaga memberSaga) {
        return new NotificationMessageListenerImpl(notificationProfitCalculationRequestHelper, memberSaga);
    }

    @Bean
    ProfitNoticeRouter memberInbound(
            final MessageBus bus,
            final NotificationMessagingDataMapper notificationMessagingDataMapper) {
        return new ProfitNoticeRouter(bus::enqueue, notificationMessagingDataMapper);
    }

    @Bean
    NotificationCreationRequestMemoryListener memberNotificationCreationListener(
            final NotificationMessageListenerImpl notifications,
            final NotificationMessagingDataMapper notificationMessagingDataMapper) {
        return new NotificationCreationRequestMemoryListener(notifications, notificationMessagingDataMapper);
    }

    @Bean
    ProfitCalculationResponseMemoryListener memberResponses(
            final NotificationMessageListenerImpl notifications,
            final ProductProfitCalculationMessagingDataMapper productProfitCalculationMessagingDataMapper) {
        return new ProfitCalculationResponseMemoryListener(notifications, productProfitCalculationMessagingDataMapper);
    }

    @Bean
    ProfitCalculationRequestMemoryPublisher memberProfitCalculationRequestMemoryPublisher(
            final MessageBus bus,
            final ProductProfitCalculationMessagingDataMapper productProfitCalculationMessagingDataMapper) {
        return new ProfitCalculationRequestMemoryPublisher(bus::enqueue, productProfitCalculationMessagingDataMapper);
    }

    @Bean
    ProductOutboxScheduler memberCalculationOutbound(
            final ProductOutboxHelper memberCalculationHelper,
            final ProfitCalculationRequestMemoryPublisher profitCalculationRequestMemoryPublisher) {
        return new ProductOutboxScheduler(
                memberCalculationHelper, profitCalculationRequestMemoryPublisher);
    }

    @Bean
    OpportunityResponseMemoryPublisher memberOpportunityResponseMemoryPublisher(
            @Qualifier("receiptSink") final Consumer<OpportunityReceiptMessage> receipts,
            final NotificationMessagingDataMapper notificationMessagingDataMapper) {
        return new OpportunityResponseMemoryPublisher(receipts, notificationMessagingDataMapper);
    }

    @Bean
    OpportunityOutboxScheduler memberReceiptOutbound(
            final OpportunityOutboxHelper memberReceiptHelper,
            final OpportunityResponseMemoryPublisher opportunityResponseMemoryPublisher) {
        return new OpportunityOutboxScheduler(memberReceiptHelper, opportunityResponseMemoryPublisher);
    }

    @Bean
    NotificationQueryService memberNotificationQueries(
            final NotificationRepositoryImpl notificationRepository,
            final NotificationDataMapper notificationDataMapper) {
        return new NotificationQueryService(notificationRepository, notificationDataMapper);
    }

    @Bean
    DiscordDeliveryMemoryPublisher memberDiscordDeliveryMemoryPublisher(
            @Qualifier("deliverySender") final Predicate<DiscordDeliveryMessage> send,
            final NotificationMessagingDataMapper notificationMessagingDataMapper) {
        return new DiscordDeliveryMemoryPublisher(send, notificationMessagingDataMapper);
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

    @Bean
    DeliveryOutboxDataAccessMapper memberDeliveryOutboxDataAccessMapper() {
        return new DeliveryOutboxDataAccessMapper();
    }

    @Bean
    MemberDataAccessMapper memberDataAccessMapper() {
        return new MemberDataAccessMapper();
    }

    @Bean
    MemberDataMapper memberDataMapper() {
        return new MemberDataMapper();
    }

    @Bean
    NotificationDataAccessMapper memberNotificationDataAccessMapper() {
        return new NotificationDataAccessMapper();
    }

    @Bean
    NotificationDataMapper memberNotificationDataMapper() {
        return new NotificationDataMapper();
    }

    @Bean
    NotificationMessagingDataMapper memberNotificationMessagingDataMapper() {
        return new NotificationMessagingDataMapper();
    }

    @Bean
    OpportunityOutboxDataAccessMapper memberOpportunityOutboxDataAccessMapper() {
        return new OpportunityOutboxDataAccessMapper();
    }

    @Bean
    ProductOutboxDataAccessMapper memberProductOutboxDataAccessMapper() {
        return new ProductOutboxDataAccessMapper();
    }

    @Bean
    ProductProfitCalculationMessagingDataMapper memberProductProfitCalculationMessagingDataMapper() {
        return new ProductProfitCalculationMessagingDataMapper();
    }
}
