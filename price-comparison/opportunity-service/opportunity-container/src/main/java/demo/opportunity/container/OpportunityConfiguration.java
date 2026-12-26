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
import demo.opportunity.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.opportunity.application.outbox.scheduler.replacement.ReplacementOutboxScheduler;
import demo.opportunity.dataaccess.adapter.ContributionRepositoryImpl;
import demo.opportunity.dataaccess.adapter.ReplacementOutboxRepositoryImpl;
import demo.opportunity.dataaccess.adapter.OpportunityMemoryTransaction;
import demo.opportunity.dataaccess.adapter.OpportunityRepositoryImpl;
import demo.opportunity.dataaccess.adapter.ProfitRepositoryImpl;
import demo.opportunity.dataaccess.mapper.ContributionDataAccessMapper;
import demo.opportunity.dataaccess.mapper.ReplacementOutboxDataAccessMapper;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper;
import demo.opportunity.dataaccess.mapper.ProfitDataAccessMapper;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.listener.memory.ContributionRequestMemoryListener;
import demo.opportunity.messaging.listener.memory.ProfitReleaseRequestMemoryListener;
import demo.opportunity.messaging.mapper.ContributionMessagingDataMapper;
import demo.opportunity.messaging.mapper.OpportunityMessagingDataMapper;
import demo.opportunity.messaging.publisher.memory.ContributionResponseMemoryPublisher;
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
                ReplacementOutboxHelper.class,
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
    ReplacementOutboxRepositoryImpl opportunityContributionResponses(
            final OpportunityMemoryTransaction opportunityTransaction,
            final ReplacementOutboxDataAccessMapper integrationOutboxDataAccessMapper) {
        return new ReplacementOutboxRepositoryImpl(opportunityTransaction, integrationOutboxDataAccessMapper);
    }

    @Bean
    ProfitRepositoryImpl opportunityProfitRepository(
            final OpportunityMemoryTransaction opportunityTransaction,
            final ProfitDataAccessMapper profitDataAccessMapper) {
        return new ProfitRepositoryImpl(opportunityTransaction, profitDataAccessMapper);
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
    ReplacementOutboxHelper opportunityContributionOutbox(
            final ReplacementOutboxRepositoryImpl contributionResponses) {
        return new ReplacementOutboxHelper(
                contributionResponses);
    }

    @Bean
    ContributionMessageListenerImpl opportunityContribution(
            final ContributionRepositoryImpl contributions,
            final OpportunityRepositoryImpl opportunities,
            final ReplacementOutboxHelper contributionOutbox,
            final ContributionDomainServiceImpl contributionDomain,
            final ProfitRepositoryImpl profitRepository,
            final Validator validator,
            final ContributionDataMapper contributionDataMapper) {
        return new ContributionMessageListenerImpl(
                contributions, opportunities, contributionOutbox, contributionDomain, profitRepository,
                validator, contributionDataMapper);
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
    ReplacementOutboxScheduler opportunityContributionOutbound(
            final ReplacementOutboxHelper contributionOutbox,
            final ContributionResponseMemoryPublisher contributionResponseMemoryPublisher) {
        return new ReplacementOutboxScheduler(
                contributionOutbox, contributionResponseMemoryPublisher);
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
            bus.subscribe(OpportunityMessages.ContributionRequest.class, contributionRequestListener::receive);
            bus.subscribe(OpportunityMessages.CancellationRequest.class, contributionRequestListener::cancel);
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
    ReplacementOutboxDataAccessMapper opportunityReplacementOutboxDataAccessMapper() {
        return new ReplacementOutboxDataAccessMapper();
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
