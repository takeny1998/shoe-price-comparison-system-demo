package demo.opportunity.container;

import demo.opportunity.application.ports.input.handler.query.ContributionQueryHandler;
import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.ContributionQueryService;
import demo.opportunity.application.ProfitApplicationService;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxScheduler;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler;
import demo.opportunity.dataaccess.adapter.ContributionRepositoryImpl;
import demo.opportunity.dataaccess.adapter.NotificationOutboxRepositoryImpl;
import demo.opportunity.dataaccess.adapter.OpportunityMemoryTransaction;
import demo.opportunity.dataaccess.adapter.OpportunityRepositoryImpl;
import demo.opportunity.dataaccess.adapter.ProfitRepositoryImpl;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.listener.memory.ContributionCancellationRequestMemoryListener;
import demo.opportunity.messaging.listener.memory.ContributionRequestMemoryListener;
import demo.opportunity.messaging.listener.memory.ProfitReleaseRequestMemoryListener;
import demo.opportunity.messaging.publisher.memory.ContributionResponseMemoryPublisher;
import demo.opportunity.messaging.publisher.memory.ProfitNotificationMemoryPublisher;
import demo.outbox.OutboxScheduler;
import jakarta.validation.Validator;
import java.time.Clock;

public final class OpportunityConfiguration {
    private OpportunityConfiguration() {}

    public static Components assemble(final Clock clock, final Validator validator, final MessageBus bus) {
        final OpportunityMemoryTransaction opportunityTransaction = new OpportunityMemoryTransaction();
        final ContributionRepositoryImpl contributions = new ContributionRepositoryImpl(opportunityTransaction);
        final OpportunityRepositoryImpl opportunities = new OpportunityRepositoryImpl(opportunityTransaction);
        final demo.opportunity.dataaccess.adapter.IntegrationOutboxRepositoryImpl contributionResponses = new demo.opportunity.dataaccess.adapter.IntegrationOutboxRepositoryImpl(opportunityTransaction);
        final ProfitRepositoryImpl profitRepository = new ProfitRepositoryImpl(opportunityTransaction);
        final NotificationOutboxRepositoryImpl profitNotices = new NotificationOutboxRepositoryImpl(opportunityTransaction);
        final ContributionDomainServiceImpl contributionDomain = new ContributionDomainServiceImpl(clock, new OpportunityDomainServiceImpl());
        final demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxHelper contributionOutbox =
                new demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxHelper(contributionResponses);
        final NotificationOutboxHelper profitOutbox = new NotificationOutboxHelper(profitNotices);
        final ContributionMessageListenerImpl contribution = new ContributionMessageListenerImpl(
                contributions, opportunities, contributionOutbox, contributionDomain, profitRepository, profitOutbox, opportunityTransaction, validator);
        final ContributionRequestMemoryListener contributionRequestListener = new ContributionRequestMemoryListener(contribution);
        final ContributionCancellationRequestMemoryListener contributionCancellationListener = new ContributionCancellationRequestMemoryListener(contribution);
        final ProfitReleaseRequestMemoryListener profitReleaseListener = new ProfitReleaseRequestMemoryListener(contribution);
        final demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxScheduler contributionOutbound =
                new demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxScheduler(
                        contributionOutbox, new ContributionResponseMemoryPublisher(bus::enqueue));
        final NotificationOutboxScheduler notificationOutbound = new NotificationOutboxScheduler(
                profitOutbox, new ProfitNotificationMemoryPublisher(bus::enqueue));
        final ProfitApplicationService profits = new ProfitApplicationService(profitRepository);
        bus.subscribe(OpportunityMessages.ContributionRequest.class, contributionRequestListener::receive);
        bus.subscribe(OpportunityMessages.CancellationRequest.class, contributionCancellationListener::receive);
        bus.subscribe(OpportunityMessages.ReleaseRequest.class, profitReleaseListener::receive);
        return new Components(new ContributionQueryService(contributions), profits, contributionOutbound, notificationOutbound);
    }

    public record Components(ContributionQueryHandler contributions, ProfitQueryHandler profits, OutboxScheduler responses, OutboxScheduler notifications) {}
}
