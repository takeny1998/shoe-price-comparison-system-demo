package demo.opportunity.container;

import demo.transaction.memory.MemoryTransactionConfiguration;
import demo.transaction.memory.MemoryTransactionManager;
import demo.transaction.memory.TransactionAdvisors;
import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.ContributionQueryService;
import demo.opportunity.application.ProfitApplicationService;
import demo.opportunity.application.mapper.ContributionDataMapper;
import demo.opportunity.application.mapper.ProfitDataMapper;
import demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxScheduler;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxScheduler;
import demo.opportunity.dataaccess.adapter.ContributionRepositoryImpl;
import demo.opportunity.dataaccess.adapter.IntegrationOutboxRepositoryImpl;
import demo.opportunity.dataaccess.adapter.NotificationOutboxRepositoryImpl;
import demo.opportunity.dataaccess.adapter.OpportunityMemoryTransaction;
import demo.opportunity.dataaccess.adapter.OpportunityRepositoryImpl;
import demo.opportunity.dataaccess.adapter.ProfitRepositoryImpl;
import demo.opportunity.dataaccess.mapper.ContributionDataAccessMapper;
import demo.opportunity.dataaccess.mapper.IntegrationOutboxDataAccessMapper;
import demo.opportunity.dataaccess.mapper.NotificationOutboxDataAccessMapper;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper;
import demo.opportunity.dataaccess.mapper.ProfitDataAccessMapper;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.listener.memory.ContributionRequestMemoryListener;
import demo.opportunity.messaging.listener.memory.ProfitReleaseRequestMemoryListener;
import demo.opportunity.messaging.mapper.ContributionMessagingDataMapper;
import demo.opportunity.messaging.mapper.OpportunityMessagingDataMapper;
import demo.opportunity.messaging.publisher.memory.ContributionResponseMemoryPublisher;
import demo.opportunity.messaging.publisher.memory.ProfitNotificationMemoryPublisher;
import jakarta.validation.Validator;
import java.time.Clock;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.interceptor.BeanFactoryTransactionAttributeSourceAdvisor;

@Configuration(proxyBeanMethods = false)
@Import(MemoryTransactionConfiguration.class)
public class OpportunityConfiguration {

    @Bean
    TransactionManager opportunityTransactionManager(final OpportunityMemoryTransaction opportunityTransaction) {
        return new MemoryTransactionManager(opportunityTransaction);
    }

    @Bean
    BeanFactoryTransactionAttributeSourceAdvisor opportunityTransactionAdvisor(
            @Qualifier("opportunityTransactionManager") final TransactionManager manager, final TransactionAdvisors advisors) {
        return advisors.constructAdvisor(manager,
                ContributionMessageListenerImpl.class,
                IntegrationOutboxHelper.class,
                NotificationOutboxHelper.class,
                ProfitApplicationService.class);
    }

    @Bean
    OpportunityMemoryTransaction opportunityTransaction() {
        return new OpportunityMemoryTransaction();
    }

    @Bean
    ContributionRepositoryImpl opportunityContributions(
            final OpportunityMemoryTransaction opportunityTransaction,
            final ContributionDataAccessMapper contributionDataAccessMapper) {
        return new ContributionRepositoryImpl(opportunityTransaction, contributionDataAccessMapper);
    }

    @Bean
    OpportunityRepositoryImpl opportunityOpportunities(
            final OpportunityMemoryTransaction opportunityTransaction,
            final OpportunityDataAccessMapper opportunityDataAccessMapper) {
        return new OpportunityRepositoryImpl(opportunityTransaction, opportunityDataAccessMapper);
    }

    @Bean
    IntegrationOutboxRepositoryImpl opportunityContributionResponses(
            final OpportunityMemoryTransaction opportunityTransaction,
            final IntegrationOutboxDataAccessMapper integrationOutboxDataAccessMapper) {
        return new IntegrationOutboxRepositoryImpl(opportunityTransaction, integrationOutboxDataAccessMapper);
    }

    @Bean
    ProfitRepositoryImpl opportunityProfitRepository(
            final OpportunityMemoryTransaction opportunityTransaction,
            final ProfitDataAccessMapper profitDataAccessMapper) {
        return new ProfitRepositoryImpl(opportunityTransaction, profitDataAccessMapper);
    }

    @Bean
    NotificationOutboxRepositoryImpl opportunityProfitNotices(
            final OpportunityMemoryTransaction opportunityTransaction,
            final NotificationOutboxDataAccessMapper notificationOutboxDataAccessMapper) {
        return new NotificationOutboxRepositoryImpl(opportunityTransaction, notificationOutboxDataAccessMapper);
    }

    @Bean
    OpportunityDomainServiceImpl opportunityDomainServiceImpl() {
        return new OpportunityDomainServiceImpl();
    }

    @Bean
    ContributionDomainServiceImpl opportunityContributionDomain(final Clock clock, final OpportunityDomainServiceImpl opportunityDomainServiceImpl) {
        return new ContributionDomainServiceImpl(clock, opportunityDomainServiceImpl);
    }

    @Bean
    IntegrationOutboxHelper opportunityContributionOutbox(
            final IntegrationOutboxRepositoryImpl contributionResponses) {
        return new IntegrationOutboxHelper(
                contributionResponses);
    }

    @Bean
    NotificationOutboxHelper opportunityProfitOutbox(final NotificationOutboxRepositoryImpl profitNotices) {
        return new NotificationOutboxHelper(profitNotices);
    }

    @Bean
    ContributionMessageListenerImpl opportunityContribution(
            final ContributionRepositoryImpl contributions,
            final OpportunityRepositoryImpl opportunities,
            final IntegrationOutboxHelper contributionOutbox,
            final ContributionDomainServiceImpl contributionDomain,
            final ProfitRepositoryImpl profitRepository,
            final NotificationOutboxHelper profitOutbox,
            final Validator validator,
            final ContributionDataMapper contributionDataMapper,
            final ProfitDataMapper profitDataMapper) {
        return new ContributionMessageListenerImpl(
                contributions, opportunities, contributionOutbox, contributionDomain, profitRepository,
                profitOutbox, validator, contributionDataMapper, profitDataMapper);
    }

    @Bean
    ContributionRequestMemoryListener opportunityContributionRequestListener(
            final ContributionMessageListenerImpl contribution,
            final ContributionMessagingDataMapper contributionMessagingDataMapper) {
        return new ContributionRequestMemoryListener(contribution, contributionMessagingDataMapper);
    }

    @Bean
    ProfitReleaseRequestMemoryListener opportunityProfitReleaseListener(
            final ContributionMessageListenerImpl contribution,
            final OpportunityMessagingDataMapper opportunityMessagingDataMapper) {
        return new ProfitReleaseRequestMemoryListener(contribution, opportunityMessagingDataMapper);
    }

    @Bean
    ContributionResponseMemoryPublisher opportunityContributionResponseMemoryPublisher(
            final MessageBus bus,
            final OpportunityMessagingDataMapper opportunityMessagingDataMapper) {
        return new ContributionResponseMemoryPublisher(bus::enqueue, opportunityMessagingDataMapper);
    }

    @Bean
    IntegrationOutboxScheduler opportunityContributionOutbound(
            final IntegrationOutboxHelper contributionOutbox,
            final ContributionResponseMemoryPublisher contributionResponseMemoryPublisher) {
        return new IntegrationOutboxScheduler(
                contributionOutbox, contributionResponseMemoryPublisher);
    }

    @Bean
    ProfitNotificationMemoryPublisher opportunityProfitNotificationMemoryPublisher(
            final MessageBus bus,
            final OpportunityMessagingDataMapper opportunityMessagingDataMapper) {
        return new ProfitNotificationMemoryPublisher(bus::enqueue, opportunityMessagingDataMapper);
    }

    @Bean
    NotificationOutboxScheduler opportunityNotificationOutbound(
            final NotificationOutboxHelper profitOutbox,
            final ProfitNotificationMemoryPublisher profitNotificationMemoryPublisher) {
        return new NotificationOutboxScheduler(profitOutbox, profitNotificationMemoryPublisher);
    }

    @Bean
    ProfitApplicationService opportunityProfits(
            final ProfitRepositoryImpl profitRepository,
            final ProfitDataMapper profitDataMapper) {
        return new ProfitApplicationService(profitRepository, profitDataMapper);
    }

    @Bean
    ContributionQueryService opportunityContributionQueries(final ContributionRepositoryImpl contributions) {
        return new ContributionQueryService(contributions);
    }

    @Bean
    SmartInitializingSingleton opportunitySubscriptions(
            final MessageBus bus,
            final ContributionRequestMemoryListener contributionRequestListener,
            final ProfitReleaseRequestMemoryListener profitReleaseListener) {
        return () -> {
            bus.subscribe(OpportunityMessages.ContributionCommand.class, contributionRequestListener::receive);
            bus.subscribe(OpportunityMessages.ReleaseRequest.class, profitReleaseListener::receive);
        };
    }

    @Bean
    ContributionDataAccessMapper opportunityContributionDataAccessMapper(
            final OpportunityDataAccessMapper opportunityDataAccessMapper) {
        return new ContributionDataAccessMapper(opportunityDataAccessMapper);
    }

    @Bean
    ContributionDataMapper opportunityContributionDataMapper() {
        return new ContributionDataMapper();
    }

    @Bean
    ContributionMessagingDataMapper opportunityContributionMessagingDataMapper() {
        return new ContributionMessagingDataMapper();
    }

    @Bean
    IntegrationOutboxDataAccessMapper opportunityIntegrationOutboxDataAccessMapper() {
        return new IntegrationOutboxDataAccessMapper();
    }

    @Bean
    NotificationOutboxDataAccessMapper opportunityNotificationOutboxDataAccessMapper() {
        return new NotificationOutboxDataAccessMapper();
    }

    @Bean
    OpportunityDataAccessMapper opportunityDataAccessMapper() {
        return new OpportunityDataAccessMapper();
    }

    @Bean
    OpportunityMessagingDataMapper opportunityMessagingDataMapper() {
        return new OpportunityMessagingDataMapper();
    }

    @Bean
    ProfitDataAccessMapper opportunityProfitDataAccessMapper() {
        return new ProfitDataAccessMapper();
    }

    @Bean
    ProfitDataMapper opportunityProfitDataMapper() {
        return new ProfitDataMapper();
    }
}
