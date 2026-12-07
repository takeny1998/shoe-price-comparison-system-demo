package demo.catalog.container;

import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.ports.input.service.CatalogApplicationService;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.dataaccess.adapter.CatalogBindingReferenceRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogEntryRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogMemoryTransaction;
import demo.catalog.dataaccess.adapter.ProductOutboxRepositoryImpl;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.catalog.messaging.publisher.memory.ProductReintegrationRequestMemoryPublisher;
import demo.common.messaging.MessageBus;
import demo.outbox.OutboxScheduler;
import jakarta.validation.Validator;
import java.time.Clock;

public final class CatalogConfiguration {
    private CatalogConfiguration() {}

    public static Components assemble(final Clock clock, final Validator validator, final MessageBus bus) {
        final CatalogMemoryTransaction catalogTransaction = new CatalogMemoryTransaction();
        final CatalogEntryRepositoryImpl catalogRepository = new CatalogEntryRepositoryImpl(catalogTransaction);
        final CatalogBindingReferenceRepositoryImpl bindingReferences = new CatalogBindingReferenceRepositoryImpl(catalogTransaction);
        final ProductOutboxRepositoryImpl interpretations = new ProductOutboxRepositoryImpl(catalogTransaction);
        final demo.catalog.application.outbox.scheduler.product.ProductOutboxHelper catalogOutbox =
                new demo.catalog.application.outbox.scheduler.product.ProductOutboxHelper(interpretations);
        final CatalogApplicationServiceImpl catalog = new CatalogApplicationServiceImpl(catalogRepository, bindingReferences, catalogOutbox, catalogTransaction,
                new CatalogDomainServiceImpl(clock), new CatalogEntryDataMapper(), validator);
        final demo.catalog.application.outbox.scheduler.product.ProductOutboxScheduler interpretation = new demo.catalog.application.outbox.scheduler.product.ProductOutboxScheduler(catalogOutbox, new ProductReintegrationRequestMemoryPublisher(bus::enqueue));
        return new Components(catalog, interpretation);
    }

    public record Components(CatalogApplicationService application, OutboxScheduler outbox) {}
}
