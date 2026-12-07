package demo.opportunity.container;

import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.ContributionQueryService;
import demo.opportunity.application.ProfitApplicationService;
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
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.listener.memory.ContributionRequestMemoryListener;
import demo.opportunity.messaging.listener.memory.ProfitReleaseRequestMemoryListener;
import demo.opportunity.messaging.publisher.memory.ContributionResponseMemoryPublisher;
import demo.opportunity.messaging.publisher.memory.ProfitNotificationMemoryPublisher;
import jakarta.validation.Validator;
import java.time.Clock;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpportunityConfiguration {

    @Bean
    OpportunityMemoryTransaction opportunityTransaction() {
        return new OpportunityMemoryTransaction();
    }

    @Bean
    ContributionRepositoryImpl opportunityContributions(final OpportunityMemoryTransaction opportunityTransaction) {
        return new ContributionRepositoryImpl(opportunityTransaction);
    }

    @Bean
    OpportunityRepositoryImpl opportunityOpportunities(final OpportunityMemoryTransaction opportunityTransaction) {
        return new OpportunityRepositoryImpl(opportunityTransaction);
    }

    @Bean
    IntegrationOutboxRepositoryImpl opportunityContributionResponses(final OpportunityMemoryTransaction opportunityTransaction) {
        return new IntegrationOutboxRepositoryImpl(opportunityTransaction);
    }

    @Bean
    ProfitRepositoryImpl opportunityProfitRepository(final OpportunityMemoryTransaction opportunityTransaction) {
        return new ProfitRepositoryImpl(opportunityTransaction);
    }

    @Bean
    NotificationOutboxRepositoryImpl opportunityProfitNotices(final OpportunityMemoryTransaction opportunityTransaction) {
        return new NotificationOutboxRepositoryImpl(opportunityTransaction);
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
            final OpportunityMemoryTransaction opportunityTransaction,
            final Validator validator) {
        return new ContributionMessageListenerImpl(
                contributions, opportunities, contributionOutbox, contributionDomain, profitRepository,
                profitOutbox, opportunityTransaction, validator);
    }

    @Bean
    ContributionRequestMemoryListener opportunityContributionRequestListener(final ContributionMessageListenerImpl contribution) {
        return new ContributionRequestMemoryListener(contribution);
    }

    @Bean
    ProfitReleaseRequestMemoryListener opportunityProfitReleaseListener(final ContributionMessageListenerImpl contribution) {
        return new ProfitReleaseRequestMemoryListener(contribution);
    }

    @Bean
    ContributionResponseMemoryPublisher opportunityContributionResponseMemoryPublisher(final MessageBus bus) {
        return new ContributionResponseMemoryPublisher(bus::enqueue);
    }

    @Bean
    IntegrationOutboxScheduler opportunityContributionOutbound(
            final IntegrationOutboxHelper contributionOutbox,
            final ContributionResponseMemoryPublisher contributionResponseMemoryPublisher) {
        return new IntegrationOutboxScheduler(
                contributionOutbox, contributionResponseMemoryPublisher);
    }

    @Bean
    ProfitNotificationMemoryPublisher opportunityProfitNotificationMemoryPublisher(final MessageBus bus) {
        return new ProfitNotificationMemoryPublisher(bus::enqueue);
    }

    @Bean
    NotificationOutboxScheduler opportunityNotificationOutbound(
            final NotificationOutboxHelper profitOutbox,
            final ProfitNotificationMemoryPublisher profitNotificationMemoryPublisher) {
        return new NotificationOutboxScheduler(profitOutbox, profitNotificationMemoryPublisher);
    }

    @Bean
    ProfitApplicationService opportunityProfits(final ProfitRepositoryImpl profitRepository) {
        return new ProfitApplicationService(profitRepository);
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
}
