package demo.integration.container;

import demo.integration.application.ports.input.service.IntegrationApplicationService;
import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.integration.application.IntegrationApplicationServiceImpl;
import demo.integration.application.IntegrationApprovalSaga;
import demo.integration.application.IntegrationContributionSaga;
import demo.integration.application.IntegrationCreateHelper;
import demo.integration.application.IntegrationMessageListenerImpl;
import demo.integration.application.IntegrationSagaHelper;
import demo.integration.application.mapper.IntegrationDataMapper;
import demo.integration.application.outbox.scheduler.IntegrationOutboxScheduler;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.outbox.scheduler.observation.IntegrationCreateResponseOutboxScheduler;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.integration.dataaccess.adapter.IntegrationContributionOutboxRepositoryImpl;
import demo.integration.dataaccess.adapter.IntegrationMemoryTransaction;
import demo.integration.dataaccess.adapter.IntegrationOutboxDispatchRepositoryImpl;
import demo.integration.dataaccess.adapter.IntegrationRepositoryImpl;
import demo.integration.dataaccess.adapter.ObservationOutboxRepositoryImpl;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.messaging.listener.memory.ContributionResponseMemoryListener;
import demo.integration.messaging.listener.memory.IntegrationRequestMemoryListener;
import demo.integration.messaging.listener.memory.ProductApprovalResponseMemoryListener;
import demo.integration.messaging.message.CreationResponseMessage;
import demo.integration.messaging.publisher.memory.ContributionCancellationRequestMemoryPublisher;
import demo.integration.messaging.publisher.memory.IntegrationContributionRequestMemoryPublisher;
import demo.integration.messaging.publisher.memory.IntegrationCreateResponseMemoryPublisher;
import demo.integration.messaging.publisher.memory.ProductApprovalRequestMemoryPublisher;
import demo.integration.messaging.publisher.memory.ProfitReleaseRequestMemoryPublisher;
import demo.outbox.OutboxScheduler;
import jakarta.validation.Validator;
import java.time.Clock;
import java.util.function.Consumer;

public final class IntegrationConfiguration {
    private IntegrationConfiguration() {}

    public static Components assemble(final Clock clock, final Validator validator, final MessageBus bus,
                                      final Consumer<CreationResponseMessage> integrationResponses) {
        final IntegrationMemoryTransaction integrationTransaction = new IntegrationMemoryTransaction();
        final IntegrationRepositoryImpl integrations = new IntegrationRepositoryImpl(integrationTransaction);
        final IntegrationContributionOutboxRepositoryImpl integrationContributions = new IntegrationContributionOutboxRepositoryImpl(integrationTransaction);
        final ObservationOutboxRepositoryImpl integrationObservations = new ObservationOutboxRepositoryImpl(integrationTransaction);
        final IntegrationOutboxDispatchRepositoryImpl integrationDispatch = new IntegrationOutboxDispatchRepositoryImpl(integrationTransaction);
        final IntegrationDomainServiceImpl integrationDomain = new IntegrationDomainServiceImpl(clock);
        final IntegrationDataMapper integrationMapper = new IntegrationDataMapper();
        final IntegrationContributionOutboxHelper integrationContributionHelper = new IntegrationContributionOutboxHelper(integrationContributions);
        final ObservationOutboxHelper integrationObservationHelper = new ObservationOutboxHelper(integrationObservations);
        final IntegrationSagaHelper integrationSagaHelper = new IntegrationSagaHelper(integrations);
        final IntegrationMessageListenerImpl integrationListener = new IntegrationMessageListenerImpl(integrations,
                new IntegrationCreateHelper(integrations, integrationContributionHelper, integrationDomain, integrationMapper),
                new IntegrationContributionSaga(integrations, integrationContributionHelper, integrationObservationHelper, integrationTransaction, integrationMapper, integrationSagaHelper),
                new IntegrationApprovalSaga(integrations, integrationContributionHelper, integrationObservationHelper, integrationTransaction, integrationDomain, integrationSagaHelper),
                validator, integrationObservationHelper, integrationTransaction, integrationMapper);
        final IntegrationRequestMemoryListener integrationRequestListener = new IntegrationRequestMemoryListener(integrationListener);
        final ContributionResponseMemoryListener contributionResponseListener = new ContributionResponseMemoryListener(integrationListener);
        final ProductApprovalResponseMemoryListener approvalResponseListener = new ProductApprovalResponseMemoryListener(integrationListener);
        final IntegrationOutboxScheduler integrationOutbound = new IntegrationOutboxScheduler(integrationDispatch, new IntegrationContributionRequestMemoryPublisher(bus::enqueue),
                new ProductApprovalRequestMemoryPublisher(bus::enqueue), new ContributionCancellationRequestMemoryPublisher(bus::enqueue),
                new ProfitReleaseRequestMemoryPublisher(bus::enqueue),
                integrationContributionHelper, integrationObservationHelper);
        final IntegrationCreateResponseOutboxScheduler integrationResponsesPublisher =
                new IntegrationCreateResponseOutboxScheduler(integrationObservationHelper, new IntegrationCreateResponseMemoryPublisher(integrationResponses));
        bus.subscribe(ProductMessages.IntegrationCreation.class, integrationRequestListener::receive);
        bus.subscribe(OpportunityMessages.ContributionResponse.class, contributionResponseListener::receive);
        bus.subscribe(ProductMessages.ApprovalResponse.class, approvalResponseListener::receive);
        return new Components(new IntegrationApplicationServiceImpl(integrations, integrationMapper), integrationOutbound, integrationResponsesPublisher);
    }

    public record Components(IntegrationApplicationService application, OutboxScheduler requests, OutboxScheduler responses) {}
}
