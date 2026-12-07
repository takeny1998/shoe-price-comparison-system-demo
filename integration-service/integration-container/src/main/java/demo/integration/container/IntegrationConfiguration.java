package demo.integration.container;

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
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxScheduler;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxScheduler;
import demo.integration.dataaccess.adapter.IntegrationContributionOutboxRepositoryImpl;
import demo.integration.dataaccess.adapter.IntegrationMemoryTransaction;
import demo.integration.dataaccess.adapter.IntegrationRepositoryImpl;
import demo.integration.dataaccess.adapter.ObservationOutboxRepositoryImpl;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.messaging.listener.memory.ContributionResponseMemoryListener;
import demo.integration.messaging.listener.memory.IntegrationRequestMemoryListener;
import demo.integration.messaging.listener.memory.ProductApprovalResponseMemoryListener;
import demo.integration.messaging.message.CreationResponseMessage;
import demo.integration.messaging.publisher.memory.IntegrationContributionRequestMemoryPublisher;
import demo.integration.messaging.publisher.memory.IntegrationCreateResponseMemoryPublisher;
import demo.integration.messaging.publisher.memory.ProductApprovalRequestMemoryPublisher;
import demo.integration.messaging.publisher.memory.ProfitReleaseRequestMemoryPublisher;
import jakarta.validation.Validator;
import java.time.Clock;
import java.util.function.Consumer;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class IntegrationConfiguration {

    @Bean
    IntegrationMemoryTransaction integrationTransaction() {
        return new IntegrationMemoryTransaction();
    }

    @Bean
    IntegrationRepositoryImpl integrationIntegrations(final IntegrationMemoryTransaction integrationTransaction) {
        return new IntegrationRepositoryImpl(integrationTransaction);
    }

    @Bean
    IntegrationContributionOutboxRepositoryImpl integrationContributions(final IntegrationMemoryTransaction integrationTransaction) {
        return new IntegrationContributionOutboxRepositoryImpl(integrationTransaction);
    }

    @Bean
    ObservationOutboxRepositoryImpl integrationObservations(final IntegrationMemoryTransaction integrationTransaction) {
        return new ObservationOutboxRepositoryImpl(integrationTransaction);
    }

    @Bean
    IntegrationDomainServiceImpl integrationDomain(final Clock clock) {
        return new IntegrationDomainServiceImpl(clock);
    }

    @Bean
    IntegrationDataMapper integrationMapper() {
        return new IntegrationDataMapper();
    }

    @Bean
    IntegrationContributionOutboxHelper integrationContributionHelper(final IntegrationContributionOutboxRepositoryImpl integrationContributions) {
        return new IntegrationContributionOutboxHelper(integrationContributions);
    }

    @Bean
    ObservationOutboxHelper integrationObservationHelper(final ObservationOutboxRepositoryImpl integrationObservations) {
        return new ObservationOutboxHelper(integrationObservations);
    }

    @Bean
    IntegrationSagaHelper integrationSagaHelper(final IntegrationRepositoryImpl integrations) {
        return new IntegrationSagaHelper(integrations);
    }

    @Bean
    IntegrationCreateHelper integrationCreateHelper(
            final IntegrationRepositoryImpl integrations,
            final IntegrationContributionOutboxHelper integrationContributionHelper,
            final IntegrationDomainServiceImpl integrationDomain,
            final IntegrationDataMapper integrationMapper) {
        return new IntegrationCreateHelper(
                integrations, integrationContributionHelper, integrationDomain, integrationMapper);
    }

    @Bean
    IntegrationContributionSaga integrationContributionSaga(
            final IntegrationRepositoryImpl integrations,
            final IntegrationContributionOutboxHelper integrationContributionHelper,
            final ObservationOutboxHelper integrationObservationHelper,
            final IntegrationMemoryTransaction integrationTransaction,
            final IntegrationDataMapper integrationMapper,
            final IntegrationSagaHelper integrationSagaHelper) {
        return new IntegrationContributionSaga(
                integrations, integrationContributionHelper, integrationObservationHelper,
                integrationTransaction, integrationMapper, integrationSagaHelper);
    }

    @Bean
    IntegrationApprovalSaga integrationApprovalSaga(
            final IntegrationRepositoryImpl integrations,
            final IntegrationContributionOutboxHelper integrationContributionHelper,
            final ObservationOutboxHelper integrationObservationHelper,
            final IntegrationMemoryTransaction integrationTransaction,
            final IntegrationDomainServiceImpl integrationDomain,
            final IntegrationSagaHelper integrationSagaHelper) {
        return new IntegrationApprovalSaga(
                integrations, integrationContributionHelper, integrationObservationHelper,
                integrationTransaction, integrationDomain, integrationSagaHelper);
    }

    @Bean
    IntegrationMessageListenerImpl integrationListener(
            final IntegrationRepositoryImpl integrations,
            final IntegrationCreateHelper integrationCreateHelper,
            final IntegrationContributionSaga integrationContributionSaga,
            final IntegrationApprovalSaga integrationApprovalSaga,
            final Validator validator,
            final ObservationOutboxHelper integrationObservationHelper,
            final IntegrationMemoryTransaction integrationTransaction,
            final IntegrationDataMapper integrationMapper) {
        return new IntegrationMessageListenerImpl(
                integrations, integrationCreateHelper, integrationContributionSaga, integrationApprovalSaga,
                validator, integrationObservationHelper, integrationTransaction, integrationMapper);
    }

    @Bean
    IntegrationRequestMemoryListener integrationRequestListener(final IntegrationMessageListenerImpl integrationListener) {
        return new IntegrationRequestMemoryListener(integrationListener);
    }

    @Bean
    ContributionResponseMemoryListener integrationContributionResponseListener(final IntegrationMessageListenerImpl integrationListener) {
        return new ContributionResponseMemoryListener(integrationListener);
    }

    @Bean
    ProductApprovalResponseMemoryListener integrationApprovalResponseListener(final IntegrationMessageListenerImpl integrationListener) {
        return new ProductApprovalResponseMemoryListener(integrationListener);
    }

    @Bean
    IntegrationContributionRequestMemoryPublisher integrationContributionRequestMemoryPublisher(final MessageBus bus) {
        return new IntegrationContributionRequestMemoryPublisher(bus::enqueue);
    }

    @Bean
    IntegrationContributionOutboxScheduler integrationOutbound(
            final IntegrationContributionOutboxHelper integrationContributionHelper,
            final IntegrationContributionRequestMemoryPublisher integrationContributionRequestMemoryPublisher) {
        return new IntegrationContributionOutboxScheduler(
                integrationContributionHelper, integrationContributionRequestMemoryPublisher);
    }

    @Bean
    ProductApprovalRequestMemoryPublisher integrationProductApprovalRequestMemoryPublisher(final MessageBus bus) {
        return new ProductApprovalRequestMemoryPublisher(bus::enqueue);
    }

    @Bean
    IntegrationCreateResponseMemoryPublisher integrationCreateResponseMemoryPublisher(
            @Qualifier("integrationResponseSink") final Consumer<CreationResponseMessage> integrationResponses) {
        return new IntegrationCreateResponseMemoryPublisher(integrationResponses);
    }

    @Bean
    ProfitReleaseRequestMemoryPublisher integrationProfitReleaseRequestMemoryPublisher(final MessageBus bus) {
        return new ProfitReleaseRequestMemoryPublisher(bus::enqueue);
    }

    @Bean
    ObservationOutboxScheduler integrationResponsesPublisher(
            final ObservationOutboxHelper integrationObservationHelper,
            final ProductApprovalRequestMemoryPublisher productApprovalRequestMemoryPublisher,
            final IntegrationCreateResponseMemoryPublisher integrationCreateResponseMemoryPublisher,
            final ProfitReleaseRequestMemoryPublisher profitReleaseRequestMemoryPublisher) {
        return new ObservationOutboxScheduler(
                integrationObservationHelper, productApprovalRequestMemoryPublisher,
                integrationCreateResponseMemoryPublisher, profitReleaseRequestMemoryPublisher);
    }

    @Bean
    IntegrationApplicationServiceImpl integrationApplication(
            final IntegrationRepositoryImpl integrations,
            final IntegrationDataMapper integrationMapper) {
        return new IntegrationApplicationServiceImpl(integrations, integrationMapper);
    }

    @Bean
    SmartInitializingSingleton integrationSubscriptions(
            final MessageBus bus,
            final IntegrationRequestMemoryListener integrationRequestListener,
            final ContributionResponseMemoryListener contributionResponseListener,
            final ProductApprovalResponseMemoryListener approvalResponseListener) {
        return () -> {
            bus.subscribe(ProductMessages.IntegrationCreation.class, integrationRequestListener::receive);
            bus.subscribe(OpportunityMessages.ContributionResponse.class, contributionResponseListener::receive);
            bus.subscribe(ProductMessages.ApprovalResponse.class, approvalResponseListener::receive);
        };
    }
}
