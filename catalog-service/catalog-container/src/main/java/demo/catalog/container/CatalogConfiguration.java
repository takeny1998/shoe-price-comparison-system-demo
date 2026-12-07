package demo.catalog.container;

import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.catalog.application.outbox.scheduler.product.ProductOutboxScheduler;
import demo.catalog.dataaccess.adapter.CatalogBindingReferenceRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogEntryRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogMemoryTransaction;
import demo.catalog.dataaccess.adapter.ProductOutboxRepositoryImpl;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.catalog.messaging.publisher.memory.ProductReintegrationRequestMemoryPublisher;
import demo.common.messaging.MessageBus;
import jakarta.validation.Validator;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class CatalogConfiguration {

    @Bean
    CatalogMemoryTransaction catalogTransaction() {
        return new CatalogMemoryTransaction();
    }

    @Bean
    CatalogEntryRepositoryImpl catalogRepository(final CatalogMemoryTransaction catalogTransaction) {
        return new CatalogEntryRepositoryImpl(catalogTransaction);
    }

    @Bean
    CatalogBindingReferenceRepositoryImpl catalogBindingReferences(final CatalogMemoryTransaction catalogTransaction) {
        return new CatalogBindingReferenceRepositoryImpl(catalogTransaction);
    }

    @Bean
    ProductOutboxRepositoryImpl catalogInterpretations(final CatalogMemoryTransaction catalogTransaction) {
        return new ProductOutboxRepositoryImpl(catalogTransaction);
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
            final CatalogMemoryTransaction catalogTransaction,
            final CatalogDomainServiceImpl catalogDomainServiceImpl,
            final CatalogEntryDataMapper catalogEntryDataMapper,
            final Validator validator) {
        return new CatalogApplicationServiceImpl(
                catalogRepository, bindingReferences, catalogOutbox, catalogTransaction,
                catalogDomainServiceImpl, catalogEntryDataMapper, validator);
    }

    @Bean
    ProductReintegrationRequestMemoryPublisher catalogProductReintegrationRequestMemoryPublisher(final MessageBus bus) {
        return new ProductReintegrationRequestMemoryPublisher(bus::enqueue);
    }

    @Bean
    ProductOutboxScheduler catalogInterpretation(
            final ProductOutboxHelper catalogOutbox,
            final ProductReintegrationRequestMemoryPublisher productReintegrationRequestMemoryPublisher) {
        return new ProductOutboxScheduler(
                catalogOutbox, productReintegrationRequestMemoryPublisher);
    }
}
