package demo.replacement.container;

import demo.transaction.memory.MemoryTransactionConfiguration;
import demo.transaction.memory.MemoryTransactionManager;
import demo.transaction.memory.TransactionAdvisors;
import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.CollectionMessages;
import demo.replacement.application.ReplacementApplicationServiceImpl;
import demo.replacement.application.ReplacementApprovalSaga;
import demo.replacement.application.ReplacementUpdateSaga;
import demo.replacement.application.ReplacementMessageListenerImpl;
import demo.replacement.application.ReplacementSagaHelper;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxScheduler;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxHelper;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxScheduler;
import demo.replacement.dataaccess.adapter.MarketOutboxRepositoryImpl;
import demo.replacement.dataaccess.adapter.CollectionOutboxRepositoryImpl;
import demo.replacement.dataaccess.adapter.ReplacementMemoryTransaction;
import demo.replacement.dataaccess.adapter.ReplacementRepositoryImpl;
import demo.replacement.dataaccess.mapper.MarketOutboxDataAccessMapper;
import demo.replacement.dataaccess.mapper.CollectionOutboxDataAccessMapper;
import demo.replacement.dataaccess.mapper.ReplacementDataAccessMapper;
import demo.replacement.domain.ReplacementDomainServiceImpl;
import demo.replacement.messaging.listener.memory.UpdateResponseMemoryListener;
import demo.replacement.messaging.listener.memory.ReplacementRequestMemoryListener;
import demo.replacement.messaging.listener.memory.CollectionApprovalResponseMemoryListener;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;
import demo.replacement.messaging.publisher.memory.MarketRequestMemoryPublisher;
import demo.replacement.messaging.publisher.memory.CollectionRequestMemoryPublisher;
import jakarta.validation.Validator;
import java.time.Clock;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.interceptor.BeanFactoryTransactionAttributeSourceAdvisor;

@Configuration(proxyBeanMethods = false)
@Import(MemoryTransactionConfiguration.class)
public class ReplacementConfiguration {
    @Bean
    TransactionManager replacementTransactionManager(final ReplacementMemoryTransaction transaction) {
        return new MemoryTransactionManager(transaction);
    }

    @Bean
    BeanFactoryTransactionAttributeSourceAdvisor replacementTransactionAdvisor(
            @Qualifier("replacementTransactionManager") final TransactionManager manager, final TransactionAdvisors advisors) {
        return advisors.constructAdvisor(manager, ReplacementApplicationServiceImpl.class, ReplacementApprovalSaga.class,
                ReplacementUpdateSaga.class, ReplacementMessageListenerImpl.class, ReplacementSagaHelper.class,
                MarketOutboxHelper.class, CollectionOutboxHelper.class);
    }

    @Bean
    ReplacementMemoryTransaction replacementTransaction() {
        return new ReplacementMemoryTransaction();
    }

    @Bean
    ReplacementRepositoryImpl replacements(final ReplacementMemoryTransaction transaction, final ReplacementDataAccessMapper mapper) {
        return new ReplacementRepositoryImpl(transaction, mapper);
    }

    @Bean
    MarketOutboxRepositoryImpl replacementMarketOutbox(final ReplacementMemoryTransaction transaction, final MarketOutboxDataAccessMapper mapper) {
        return new MarketOutboxRepositoryImpl(transaction, mapper);
    }

    @Bean
    CollectionOutboxRepositoryImpl replacementCollectionOutbox(final ReplacementMemoryTransaction transaction,
                                                               final CollectionOutboxDataAccessMapper mapper) {
        return new CollectionOutboxRepositoryImpl(transaction, mapper);
    }

    @Bean
    ReplacementDomainServiceImpl replacementDomain(final Clock clock) {
        return new ReplacementDomainServiceImpl(clock);
    }

    @Bean
    ReplacementDataMapper replacementMapper() {
        return new ReplacementDataMapper();
    }

    @Bean
    MarketOutboxHelper replacementMarketHelper(final MarketOutboxRepositoryImpl repository) {
        return new MarketOutboxHelper(repository);
    }

    @Bean
    CollectionOutboxHelper replacementCollectionHelper(final CollectionOutboxRepositoryImpl repository) {
        return new CollectionOutboxHelper(repository);
    }

    @Bean
    ReplacementSagaHelper replacementSagaHelper(final ReplacementRepositoryImpl repository) {
        return new ReplacementSagaHelper(repository);
    }

    @Bean
    ReplacementUpdateSaga replacementUpdateSaga(final ReplacementRepositoryImpl repository, final MarketOutboxHelper market,
            final CollectionOutboxHelper collection, final ReplacementDomainServiceImpl domain,
            final ReplacementDataMapper mapper, final ReplacementSagaHelper sagaHelper) {
        return new ReplacementUpdateSaga(repository, market, collection, domain, mapper, sagaHelper);
    }

    @Bean
    ReplacementApprovalSaga replacementApprovalSaga(final ReplacementRepositoryImpl repository, final MarketOutboxHelper market,
            final CollectionOutboxHelper collection, final ReplacementDomainServiceImpl domain,
            final ReplacementDataMapper mapper, final ReplacementSagaHelper sagaHelper) {
        return new ReplacementApprovalSaga(repository, market, collection, domain, mapper, sagaHelper);
    }

    @Bean
    ReplacementMessageListenerImpl replacementListener(final ReplacementRepositoryImpl repository,
            final ReplacementDomainServiceImpl domain, final ReplacementDataMapper mapper, final MarketOutboxHelper market,
            final ReplacementUpdateSaga update, final ReplacementApprovalSaga approval, final Validator validator) {
        return new ReplacementMessageListenerImpl(repository, domain, mapper, market, update, approval, validator);
    }

    @Bean
    ReplacementRequestMemoryListener replacementRequestListener(final ReplacementMessageListenerImpl listener,
                                                               final ReplacementMessagingDataMapper mapper) {
        return new ReplacementRequestMemoryListener(listener, mapper);
    }

    @Bean
    UpdateResponseMemoryListener replacementUpdateResponseListener(final ReplacementMessageListenerImpl listener,
                                                                 final ReplacementMessagingDataMapper mapper) {
        return new UpdateResponseMemoryListener(listener, mapper);
    }

    @Bean
    CollectionApprovalResponseMemoryListener replacementApprovalResponseListener(final ReplacementMessageListenerImpl listener,
                                                                                final ReplacementMessagingDataMapper mapper) {
        return new CollectionApprovalResponseMemoryListener(listener, mapper);
    }

    @Bean
    MarketRequestMemoryPublisher replacementMarketPublisher(final MessageBus bus, final ReplacementMessagingDataMapper mapper) {
        return new MarketRequestMemoryPublisher(bus::enqueue, mapper);
    }

    @Bean
    CollectionRequestMemoryPublisher replacementCollectionPublisher(final MessageBus bus, final ReplacementMessagingDataMapper mapper) {
        return new CollectionRequestMemoryPublisher(bus::enqueue, mapper);
    }

    @Bean
    MarketOutboxScheduler replacementMarketOutbound(final MarketOutboxHelper helper, final MarketRequestMemoryPublisher publisher) {
        return new MarketOutboxScheduler(helper, publisher);
    }

    @Bean
    CollectionOutboxScheduler replacementCollectionOutbound(final CollectionOutboxHelper helper, final CollectionRequestMemoryPublisher publisher) {
        return new CollectionOutboxScheduler(helper, publisher);
    }

    @Bean
    ReplacementApplicationServiceImpl replacementApplication(final ReplacementRepositoryImpl repository, final ReplacementDataMapper mapper) {
        return new ReplacementApplicationServiceImpl(repository, mapper);
    }

    @Bean
    SmartInitializingSingleton replacementSubscriptions(final MessageBus bus, final ReplacementRequestMemoryListener requests,
            final UpdateResponseMemoryListener updates, final CollectionApprovalResponseMemoryListener approvals) {
        return () -> {
            bus.subscribe(CollectionMessages.ReplacementRequest.class, requests::receive);
            bus.subscribe(OpportunityMessages.ContributionResponse.class, updates::receive);
            bus.subscribe(CollectionMessages.ApprovalResponse.class, approvals::receive);
        };
    }

    @Bean
    MarketOutboxDataAccessMapper replacementMarketDataAccessMapper() {
        return new MarketOutboxDataAccessMapper();
    }

    @Bean
    CollectionOutboxDataAccessMapper replacementCollectionDataAccessMapper() {
        return new CollectionOutboxDataAccessMapper();
    }

    @Bean
    ReplacementDataAccessMapper replacementDataAccessMapper() {
        return new ReplacementDataAccessMapper();
    }

    @Bean
    ReplacementMessagingDataMapper replacementMessagingDataMapper() {
        return new ReplacementMessagingDataMapper();
    }
}
