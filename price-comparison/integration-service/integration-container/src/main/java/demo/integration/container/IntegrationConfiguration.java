package demo.integration.container;

import demo.transaction.memory.MemoryTransactionConfiguration;
import demo.transaction.memory.MemoryTransactionManager;
import demo.transaction.memory.TransactionAdvisors;
import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.CollectionMessages;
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
import demo.integration.dataaccess.mapper.IntegrationContributionOutboxDataAccessMapper;
import demo.integration.dataaccess.mapper.IntegrationDataAccessMapper;
import demo.integration.dataaccess.mapper.ObservationOutboxDataAccessMapper;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.messaging.listener.memory.ContributionResponseMemoryListener;
import demo.integration.messaging.listener.memory.IntegrationRequestMemoryListener;
import demo.integration.messaging.listener.memory.ProductApprovalResponseMemoryListener;
import demo.integration.messaging.mapper.IntegrationCreateResponseMessagingDataMapper;
import demo.integration.messaging.mapper.IntegrationMessagingDataMapper;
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
import org.springframework.context.annotation.Import;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.interceptor.BeanFactoryTransactionAttributeSourceAdvisor;

@Configuration(proxyBeanMethods = false)
@Import(MemoryTransactionConfiguration.class)
public class IntegrationConfiguration {

    @Bean
    TransactionManager integrationTransactionManager(final IntegrationMemoryTransaction integrationTransaction) {
        return new MemoryTransactionManager(integrationTransaction);
    }

    @Bean
    BeanFactoryTransactionAttributeSourceAdvisor integrationTransactionAdvisor(
            @Qualifier("integrationTransactionManager") final TransactionManager manager, final TransactionAdvisors advisors) {
        return advisors.constructAdvisor(manager,
                IntegrationApplicationServiceImpl.class,
                IntegrationApprovalSaga.class,
                IntegrationContributionOutboxHelper.class,
                IntegrationContributionSaga.class,
                IntegrationCreateHelper.class,
                IntegrationMessageListenerImpl.class,
                IntegrationSagaHelper.class,
                ObservationOutboxHelper.class);
    }

    @Bean
    IntegrationMemoryTransaction integrationTransaction() {
        return new IntegrationMemoryTransaction();
    }

    @Bean
    IntegrationRepositoryImpl integrationIntegrations(
            final IntegrationMemoryTransaction integrationTransaction,
            final IntegrationDataAccessMapper integrationDataAccessMapper) {
        return new IntegrationRepositoryImpl(integrationTransaction, integrationDataAccessMapper);
    }

    @Bean
    IntegrationContributionOutboxRepositoryImpl integrationContributions(
            final IntegrationMemoryTransaction integrationTransaction,
            final IntegrationContributionOutboxDataAccessMapper integrationContributionOutboxDataAccessMapper) {
        return new IntegrationContributionOutboxRepositoryImpl(integrationTransaction, integrationContributionOutboxDataAccessMapper);
    }

    @Bean
    ObservationOutboxRepositoryImpl integrationObservations(
            final IntegrationMemoryTransaction integrationTransaction,
            final ObservationOutboxDataAccessMapper observationOutboxDataAccessMapper) {
        return new ObservationOutboxRepositoryImpl(integrationTransaction, observationOutboxDataAccessMapper);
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
            final IntegrationDataMapper integrationMapper,
            final IntegrationSagaHelper integrationSagaHelper) {
        return new IntegrationContributionSaga(
                integrations, integrationContributionHelper, integrationObservationHelper,
                integrationMapper, integrationSagaHelper);
    }

    @Bean
    IntegrationApprovalSaga integrationApprovalSaga(
            final IntegrationRepositoryImpl integrations,
            final IntegrationContributionOutboxHelper integrationContributionHelper,
            final ObservationOutboxHelper integrationObservationHelper,
            final IntegrationDomainServiceImpl integrationDomain,
            final IntegrationSagaHelper integrationSagaHelper,
            final IntegrationDataMapper integrationDataMapper) {
        return new IntegrationApprovalSaga(
                integrations, integrationContributionHelper, integrationObservationHelper,
                integrationDomain, integrationSagaHelper, integrationDataMapper);
    }

    @Bean
    IntegrationMessageListenerImpl integrationListener(
            final IntegrationRepositoryImpl integrations,
            final IntegrationCreateHelper integrationCreateHelper,
            final IntegrationContributionSaga integrationContributionSaga,
            final IntegrationApprovalSaga integrationApprovalSaga,
            final Validator validator,
            final ObservationOutboxHelper integrationObservationHelper,
            final IntegrationDataMapper integrationMapper) {
        return new IntegrationMessageListenerImpl(
                integrations, integrationCreateHelper, integrationContributionSaga, integrationApprovalSaga,
                validator, integrationObservationHelper, integrationMapper);
    }

    @Bean
    IntegrationRequestMemoryListener integrationRequestListener(
            final IntegrationMessageListenerImpl integrationListener,
            final IntegrationMessagingDataMapper integrationMessagingDataMapper) {
        return new IntegrationRequestMemoryListener(integrationListener, integrationMessagingDataMapper);
    }

    @Bean
    ContributionResponseMemoryListener integrationContributionResponseListener(
            final IntegrationMessageListenerImpl integrationListener,
            final IntegrationMessagingDataMapper integrationMessagingDataMapper) {
        return new ContributionResponseMemoryListener(integrationListener, integrationMessagingDataMapper);
    }

    @Bean
    ProductApprovalResponseMemoryListener integrationApprovalResponseListener(
            final IntegrationMessageListenerImpl integrationListener,
            final IntegrationMessagingDataMapper integrationMessagingDataMapper) {
        return new ProductApprovalResponseMemoryListener(integrationListener, integrationMessagingDataMapper);
    }

    @Bean
    IntegrationContributionRequestMemoryPublisher integrationContributionRequestMemoryPublisher(
            final MessageBus bus,
            final IntegrationMessagingDataMapper integrationMessagingDataMapper) {
        return new IntegrationContributionRequestMemoryPublisher(bus::enqueue, integrationMessagingDataMapper);
    }

    @Bean
    IntegrationContributionOutboxScheduler integrationOutbound(
            final IntegrationContributionOutboxHelper integrationContributionHelper,
            final IntegrationContributionRequestMemoryPublisher integrationContributionRequestMemoryPublisher) {
        return new IntegrationContributionOutboxScheduler(
                integrationContributionHelper, integrationContributionRequestMemoryPublisher);
    }

    @Bean
    ProductApprovalRequestMemoryPublisher integrationProductApprovalRequestMemoryPublisher(
            final MessageBus bus,
            final IntegrationMessagingDataMapper integrationMessagingDataMapper) {
        return new ProductApprovalRequestMemoryPublisher(bus::enqueue, integrationMessagingDataMapper);
    }

    @Bean
    IntegrationCreateResponseMemoryPublisher integrationCreateResponseMemoryPublisher(
            @Qualifier("integrationResponseSink") final Consumer<CreationResponseMessage> integrationResponses,
            final IntegrationCreateResponseMessagingDataMapper integrationCreateResponseMessagingDataMapper) {
        return new IntegrationCreateResponseMemoryPublisher(integrationResponses, integrationCreateResponseMessagingDataMapper);
    }

    @Bean
    ProfitReleaseRequestMemoryPublisher integrationProfitReleaseRequestMemoryPublisher(
            final MessageBus bus,
            final IntegrationMessagingDataMapper integrationMessagingDataMapper) {
        return new ProfitReleaseRequestMemoryPublisher(bus::enqueue, integrationMessagingDataMapper);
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
            bus.subscribe(CollectionMessages.ReplacementRequest.class, integrationRequestListener::receive);
            bus.subscribe(OpportunityMessages.ContributionResponse.class, contributionResponseListener::receive);
            bus.subscribe(CollectionMessages.ApprovalResponse.class, approvalResponseListener::receive);
        };
    }

    @Bean
    IntegrationContributionOutboxDataAccessMapper integrationContributionOutboxDataAccessMapper() {
        return new IntegrationContributionOutboxDataAccessMapper();
    }

    @Bean
    IntegrationCreateResponseMessagingDataMapper integrationCreateResponseMessagingDataMapper() {
        return new IntegrationCreateResponseMessagingDataMapper();
    }

    @Bean
    IntegrationDataAccessMapper integrationDataAccessMapper() {
        return new IntegrationDataAccessMapper();
    }

    @Bean
    IntegrationMessagingDataMapper integrationMessagingDataMapper() {
        return new IntegrationMessagingDataMapper();
    }

    @Bean
    ObservationOutboxDataAccessMapper integrationObservationOutboxDataAccessMapper() {
        return new ObservationOutboxDataAccessMapper();
    }
}
