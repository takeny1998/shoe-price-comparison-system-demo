package demo.collection.container;

import demo.collection.application.CollectionApplicationServiceImpl;
import demo.collection.application.CollectionMessageListenerImpl;
import demo.collection.application.mapper.CollectionDataMapper;
import demo.collection.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.collection.application.outbox.scheduler.replacement.ReplacementOutboxScheduler;
import demo.collection.dataaccess.adapter.CollectionMemoryTransaction;
import demo.collection.dataaccess.adapter.CollectionRepositoryImpl;
import demo.collection.dataaccess.adapter.ProductRepositoryImpl;
import demo.collection.dataaccess.adapter.ReplacementApprovalRepositoryImpl;
import demo.collection.dataaccess.adapter.ReplacementOutboxRepositoryImpl;
import demo.collection.dataaccess.mapper.CollectionDataAccessMapper;
import demo.collection.dataaccess.mapper.ProductDataAccessMapper;
import demo.collection.dataaccess.mapper.ReplacementApprovalDataAccessMapper;
import demo.collection.dataaccess.mapper.ReplacementOutboxDataAccessMapper;
import demo.collection.domain.CollectionDomainServiceImpl;
import demo.collection.messaging.listener.memory.CollectionApprovalRequestMemoryListener;
import demo.collection.messaging.mapper.CollectionMessagingDataMapper;
import demo.collection.messaging.publisher.memory.ReplacementApprovalResponseMemoryPublisher;
import demo.collection.messaging.publisher.memory.ReplacementRequestMemoryPublisher;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MessageBus;
import demo.transaction.memory.MemoryTransactionConfiguration;
import demo.transaction.memory.MemoryTransactionManager;
import demo.transaction.memory.TransactionAdvisors;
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
public class CollectionConfiguration {
    @Bean
    TransactionManager collectionTransactionManager(final CollectionMemoryTransaction collectionTransaction) {
        return new MemoryTransactionManager(collectionTransaction);
    }

    @Bean
    BeanFactoryTransactionAttributeSourceAdvisor collectionTransactionAdvisor(
            @Qualifier("collectionTransactionManager") final TransactionManager manager, final TransactionAdvisors advisors) {
        return advisors.constructAdvisor(manager, ReplacementOutboxHelper.class,
                CollectionApplicationServiceImpl.class, CollectionMessageListenerImpl.class);
    }

    @Bean
    CollectionMemoryTransaction collectionTransaction() {
        return new CollectionMemoryTransaction();
    }

    @Bean
    ProductRepositoryImpl collectionProducts(final CollectionMemoryTransaction transaction, final ProductDataAccessMapper mapper) {
        return new ProductRepositoryImpl(transaction, mapper);
    }

    @Bean
    CollectionRepositoryImpl collections(final CollectionMemoryTransaction transaction, final CollectionDataAccessMapper mapper) {
        return new CollectionRepositoryImpl(transaction, mapper);
    }

    @Bean
    ReplacementApprovalRepositoryImpl collectionApprovals(final CollectionMemoryTransaction transaction,
                                                          final ReplacementApprovalDataAccessMapper mapper) {
        return new ReplacementApprovalRepositoryImpl(transaction, mapper);
    }

    @Bean
    ReplacementOutboxRepositoryImpl collectionReplacementOutbox(final CollectionMemoryTransaction transaction,
                                                                final ReplacementOutboxDataAccessMapper mapper) {
        return new ReplacementOutboxRepositoryImpl(transaction, mapper);
    }

    @Bean
    ReplacementOutboxHelper collectionReplacementHelper(final ReplacementOutboxRepositoryImpl repository) {
        return new ReplacementOutboxHelper(repository);
    }

    @Bean
    ReplacementRequestMemoryPublisher collectionReplacementRequestMemoryPublisher(
            final MessageBus bus, final CollectionMessagingDataMapper mapper) {
        return new ReplacementRequestMemoryPublisher(bus::enqueue, mapper);
    }

    @Bean
    ReplacementApprovalResponseMemoryPublisher collectionApprovalResponseMemoryPublisher(
            final MessageBus bus, final CollectionMessagingDataMapper mapper) {
        return new ReplacementApprovalResponseMemoryPublisher(bus::enqueue, mapper);
    }

    @Bean
    ReplacementOutboxScheduler collectionReplacementOutbound(final ReplacementOutboxHelper helper,
            final ReplacementRequestMemoryPublisher requests, final ReplacementApprovalResponseMemoryPublisher approvals) {
        return new ReplacementOutboxScheduler(helper, requests, approvals);
    }

    @Bean
    CollectionDomainServiceImpl collectionDomain(final Clock clock) {
        return new CollectionDomainServiceImpl(clock);
    }

    @Bean
    CollectionApplicationServiceImpl collectionService(final ProductRepositoryImpl products,
            final CollectionRepositoryImpl collections, final CollectionDomainServiceImpl domain,
            final CollectionDataMapper mapper, final ReplacementOutboxHelper outbox, final Validator validator) {
        return new CollectionApplicationServiceImpl(products, collections, domain, mapper, outbox, validator);
    }

    @Bean
    CollectionMessageListenerImpl collectionListener(final ProductRepositoryImpl products,
            final CollectionRepositoryImpl collections, final ReplacementApprovalRepositoryImpl approvals,
            final CollectionDomainServiceImpl domain, final ReplacementOutboxHelper outbox,
            final CollectionDataMapper mapper, final Clock clock) {
        return new CollectionMessageListenerImpl(products, collections, approvals, domain, outbox, mapper, clock);
    }

    @Bean
    CollectionApprovalRequestMemoryListener collectionApprovalListener(
            final CollectionMessageListenerImpl listener, final CollectionMessagingDataMapper mapper) {
        return new CollectionApprovalRequestMemoryListener(listener, mapper);
    }

    @Bean
    SmartInitializingSingleton collectionSubscriptions(final MessageBus bus,
            final CollectionApprovalRequestMemoryListener listener) {
        return () -> bus.subscribe(CollectionMessages.ApprovalRequest.class, listener::receive);
    }

    @Bean
    ReplacementApprovalDataAccessMapper collectionApprovalDataAccessMapper() {
        return new ReplacementApprovalDataAccessMapper();
    }

    @Bean
    ReplacementOutboxDataAccessMapper collectionReplacementOutboxDataAccessMapper() {
        return new ReplacementOutboxDataAccessMapper();
    }

    @Bean
    CollectionDataAccessMapper collectionDataAccessMapper() {
        return new CollectionDataAccessMapper();
    }

    @Bean
    ProductDataAccessMapper productDataAccessMapper() {
        return new ProductDataAccessMapper();
    }

    @Bean
    CollectionDataMapper collectionMapper() {
        return new CollectionDataMapper();
    }

    @Bean
    CollectionMessagingDataMapper collectionMessagingDataMapper() {
        return new CollectionMessagingDataMapper();
    }
}
