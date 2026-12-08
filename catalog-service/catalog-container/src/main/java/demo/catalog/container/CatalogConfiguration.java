package demo.catalog.container;

import demo.transaction.memory.MemoryTransactionConfiguration;
import demo.transaction.memory.MemoryTransactionManager;
import demo.transaction.memory.TransactionAdvisors;
import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.catalog.application.outbox.scheduler.product.ProductOutboxScheduler;
import demo.catalog.dataaccess.adapter.CatalogBindingReferenceRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogEntryRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogMemoryTransaction;
import demo.catalog.dataaccess.adapter.ProductOutboxRepositoryImpl;
import demo.catalog.dataaccess.mapper.CatalogEntryDataAccessMapper;
import demo.catalog.dataaccess.mapper.ProductOutboxDataAccessMapper;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.catalog.messaging.mapper.ProductReintegrationRequestMessagingDataMapper;
import demo.catalog.messaging.publisher.memory.ProductReintegrationRequestMemoryPublisher;
import demo.common.messaging.MessageBus;
import jakarta.validation.Validator;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.interceptor.BeanFactoryTransactionAttributeSourceAdvisor;

@Configuration(proxyBeanMethods = false)
@Import(MemoryTransactionConfiguration.class)
public class CatalogConfiguration {

    @Bean
    TransactionManager catalogTransactionManager(final CatalogMemoryTransaction catalogTransaction) {
        return new MemoryTransactionManager(catalogTransaction);
    }

    @Bean
    BeanFactoryTransactionAttributeSourceAdvisor catalogTransactionAdvisor(
            @Qualifier("catalogTransactionManager") final TransactionManager manager, final TransactionAdvisors advisors) {
        return advisors.constructAdvisor(manager,
                CatalogApplicationServiceImpl.class,
                ProductOutboxHelper.class);
    }

    @Bean
    CatalogMemoryTransaction catalogTransaction() {
        return new CatalogMemoryTransaction();
    }

    @Bean
    CatalogEntryRepositoryImpl catalogRepository(
            final CatalogMemoryTransaction catalogTransaction,
            final CatalogEntryDataAccessMapper catalogEntryDataAccessMapper) {
        return new CatalogEntryRepositoryImpl(catalogTransaction, catalogEntryDataAccessMapper);
    }

    @Bean
    CatalogBindingReferenceRepositoryImpl catalogBindingReferences(final CatalogMemoryTransaction catalogTransaction) {
        return new CatalogBindingReferenceRepositoryImpl(catalogTransaction);
    }

    @Bean
    ProductOutboxRepositoryImpl catalogInterpretations(
            final CatalogMemoryTransaction catalogTransaction,
            final ProductOutboxDataAccessMapper productOutboxDataAccessMapper) {
        return new ProductOutboxRepositoryImpl(catalogTransaction, productOutboxDataAccessMapper);
    }

    @Bean
    ProductOutboxHelper catalogOutbox(final ProductOutboxRepositoryImpl interpretations) {
        return new ProductOutboxHelper(interpretations);
    }

    @Bean
    CatalogDomainServiceImpl catalogDomainServiceImpl(final Clock clock) {
        return new CatalogDomainServiceImpl(clock);
    }

    @Bean
    CatalogEntryDataMapper catalogEntryDataMapper() {
        return new CatalogEntryDataMapper();
    }

    @Bean
    CatalogApplicationServiceImpl catalogCatalog(
            final CatalogEntryRepositoryImpl catalogRepository,
            final CatalogBindingReferenceRepositoryImpl bindingReferences,
            final ProductOutboxHelper catalogOutbox,
            final CatalogDomainServiceImpl catalogDomainServiceImpl,
            final CatalogEntryDataMapper catalogEntryDataMapper,
            final Validator validator) {
        return new CatalogApplicationServiceImpl(
                catalogRepository, bindingReferences, catalogOutbox,
                catalogDomainServiceImpl, catalogEntryDataMapper, validator);
    }

    @Bean
    ProductReintegrationRequestMemoryPublisher catalogProductReintegrationRequestMemoryPublisher(
            final MessageBus bus,
            final ProductReintegrationRequestMessagingDataMapper productReintegrationRequestMessagingDataMapper) {
        return new ProductReintegrationRequestMemoryPublisher(bus::enqueue, productReintegrationRequestMessagingDataMapper);
    }

    @Bean
    ProductOutboxScheduler catalogInterpretation(
            final ProductOutboxHelper catalogOutbox,
            final ProductReintegrationRequestMemoryPublisher productReintegrationRequestMemoryPublisher) {
        return new ProductOutboxScheduler(
                catalogOutbox, productReintegrationRequestMemoryPublisher);
    }

    @Bean
    CatalogEntryDataAccessMapper catalogEntryDataAccessMapper() {
        return new CatalogEntryDataAccessMapper();
    }

    @Bean
    ProductOutboxDataAccessMapper catalogProductOutboxDataAccessMapper() {
        return new ProductOutboxDataAccessMapper();
    }

    @Bean
    ProductReintegrationRequestMessagingDataMapper catalogProductReintegrationRequestMessagingDataMapper() {
        return new ProductReintegrationRequestMessagingDataMapper();
    }
}
