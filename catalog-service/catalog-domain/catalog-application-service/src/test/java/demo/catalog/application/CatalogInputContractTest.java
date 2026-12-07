package demo.catalog.application;

import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterCommand;
import demo.catalog.application.ports.input.service.CatalogApplicationService.TransferBindingsCommand;
import demo.catalog.application.ports.output.repository.CatalogBindingReferenceRepository;
import demo.catalog.application.ports.output.repository.CatalogEntryRepository;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.catalog.domain.CatalogDomainService;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

final class CatalogInputContractTest {
    @Test
    void rejectsInvalidRegistrationAndTransferBeforeAccessingStorage() {
        final CatalogEntryRepository entries = mock(CatalogEntryRepository.class);
        final CatalogBindingReferenceRepository references = mock(CatalogBindingReferenceRepository.class);
        final ProductOutboxRepository outbox = mock(ProductOutboxRepository.class);
        final CatalogDomainService domain = mock(CatalogDomainService.class);
        try (ValidatorFactory validation = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            final CatalogApplicationServiceImpl catalog = new CatalogApplicationServiceImpl(
                    entries, references, new ProductOutboxHelper(outbox), domain, new CatalogEntryDataMapper(),
                    validation.getValidator());
            final BindingText binding = new BindingText("BUY-A:001");
            assertThrows(ConstraintViolationException.class,
                    () -> catalog.registerEntry(new RegisterCommand(List.of(binding, binding))));

            final CatalogEntryId same = new CatalogEntryId(UUID.randomUUID());
            assertThrows(ConstraintViolationException.class,
                    () -> catalog.transferBindings(new TransferBindingsCommand(same, same)));
            verifyNoInteractions(entries, references, outbox, domain);
        }
    }
}
