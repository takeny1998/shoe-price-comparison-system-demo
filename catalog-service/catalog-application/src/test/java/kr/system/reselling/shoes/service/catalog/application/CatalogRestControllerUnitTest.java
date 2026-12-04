package kr.system.reselling.shoes.service.catalog.application;

import jakarta.validation.ConstraintViolationException;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogEntryDomainException;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.RegisterCommand;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.RegisterResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.RegisterCommand.Variant;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ArticleCatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata.ArticleBindingMetadata;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogRestControllerUnitTest {

    private static final Instant OBSERVED_AT = Instant.parse("2026-10-02T12:00:00Z");

    @Test
    void countsRegisteredNoOpAndFailuresWhileIsolatingMetadataFailure() {
        final CatalogApplicationService service = mock(CatalogApplicationService.class);
        final CatalogRestDataMapper mapper = mock(CatalogRestDataMapper.class);
        final CatalogRestController controller = new CatalogRestController(
                service, mapper);
        final RegisterCommand articleCommand = new RegisterCommand(
                Variant.ARTICLE, BrandCode.NIKE, List.of("A-1"));
        final RegisterCommand failedSizeCommand = new RegisterCommand(
                Variant.SIZE, null, List.of("270"));
        final RegisterCommand conflictedSizeCommand = new RegisterCommand(
                Variant.SIZE, null, List.of("275"));
        final RegisterCommand noOpSizeCommand = new RegisterCommand(
                Variant.SIZE, null, List.of("US 9"));
        final RegisterCommand emptyMetadataCommand = new RegisterCommand(
                Variant.ARTICLE, BrandCode.NIKE, List.of("A-2"));
        final var article = item(articleCommand, Map.of("A-1", observation("Observed name")));
        final var failedSize = item(failedSizeCommand, null);
        final var conflictedSize = item(conflictedSizeCommand, null);
        final var noOpSize = item(noOpSizeCommand, null);
        final var emptyMetadataArticle = item(emptyMetadataCommand, null);
        final UUID entryId = UUID.randomUUID();
        final UUID bindingId = UUID.randomUUID();
        final RegisterResult articleResult = new RegisterResult(
                entryId,
                List.of(new ArticleCatalogBindingResult(
                        bindingId, entryId, "ARTICLE", BrandCode.NIKE, "A-1")),
                List.of(bindingId));
        final RegisterResult noOpResult = new RegisterResult(
                entryId,
                List.of(new ArticleCatalogBindingResult(
                        UUID.randomUUID(), entryId, "ARTICLE", BrandCode.NIKE, "A-2")),
                List.of());
        final List<ArticleBindingMetadata> observation = List.of(
                ArticleBindingMetadata.builder()
                        .catalogBindingId(bindingId)
                        .displayName("Observed name")
                        .observedAt(OBSERVED_AT)
                        .build());

        when(service.registerEntry(same(articleCommand))).thenReturn(articleResult);
        when(service.registerEntry(same(failedSizeCommand)))
                .thenThrow(new CatalogDomainException("invalid size"));
        when(service.registerEntry(same(conflictedSizeCommand)))
                .thenThrow(new CatalogEntryDomainException(
                        "CatalogEntry 등록 대상이 여러 기존 CatalogEntry와 충돌합니다."));
        when(service.registerEntry(same(noOpSizeCommand))).thenReturn(
                new RegisterResult(UUID.randomUUID(), List.of(), List.of()));
        when(service.registerEntry(same(emptyMetadataCommand))).thenReturn(noOpResult);
        when(mapper.toMetadata(
                same(articleResult.bindings()),
                same(article._metadata()),
                any(CatalogEntryRegistrationRequest.CatalogCollectionMetadata.class)))
                .thenReturn(observation);
        when(mapper.toMetadata(
                same(noOpResult.bindings()), org.mockito.ArgumentMatchers.isNull(),
                any(CatalogEntryRegistrationRequest.CatalogCollectionMetadata.class)))
                .thenReturn(List.of());
        doThrow(new IllegalStateException("metadata unavailable"))
                .when(service)
                .saveBindingMetadata(same(observation));

        final CatalogEntryRegistrationResponse response = controller
                .registerCatalogEntries(request(
                        article, failedSize, conflictedSize, noOpSize, emptyMetadataArticle))
                .getBody();

        assertThat(response).isEqualTo(new CatalogEntryRegistrationResponse(1, 2, 2));
        verify(service, times(1)).saveBindingMetadata(same(observation));
        verify(service, never()).saveBindingMetadata(List.of());
        final InOrder order = inOrder(service);
        order.verify(service).registerEntry(same(articleCommand));
        order.verify(service).registerEntry(same(failedSizeCommand));
        order.verify(service).registerEntry(same(conflictedSizeCommand));
        order.verify(service).registerEntry(same(noOpSizeCommand));
        order.verify(service).registerEntry(same(emptyMetadataCommand));
        verify(service, never()).findBindings(any());
    }

    @Test
    void continuesAfterInputPortConstraintViolation() {
        final CatalogApplicationService service = mock(CatalogApplicationService.class);
        final CatalogRestController controller = new CatalogRestController(
                service, new CatalogRestDataMapper());
        final RegisterCommand invalid = new RegisterCommand(Variant.ARTICLE, null, List.of("A-1"));
        final RegisterCommand valid = new RegisterCommand(Variant.SIZE, null, List.of("270"));
        when(service.registerEntry(same(invalid)))
                .thenThrow(new ConstraintViolationException("invalid command", java.util.Set.of()));
        when(service.registerEntry(same(valid))).thenReturn(
                new RegisterResult(UUID.randomUUID(), List.of(), List.of()));

        final CatalogEntryRegistrationResponse response = controller
                .registerCatalogEntries(request(item(invalid, null), item(valid, null)))
                .getBody();

        assertThat(response).isEqualTo(new CatalogEntryRegistrationResponse(0, 1, 1));
        verify(service).registerEntry(same(invalid));
        verify(service).registerEntry(same(valid));
    }

    @Test
    void propagatesUnexpectedRegistrationRuntimeException() {
        final CatalogApplicationService service = mock(CatalogApplicationService.class);
        final CatalogRestController controller = new CatalogRestController(
                service, new CatalogRestDataMapper());
        final RegisterCommand command = new RegisterCommand(
                Variant.ARTICLE, BrandCode.NIKE, List.of("A-1"));
        when(service.registerEntry(same(command)))
                .thenThrow(new IllegalStateException("unexpected"));

        assertThatThrownBy(() -> controller.registerCatalogEntries(
                        request(item(command, null))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("unexpected");
    }

    private static CatalogEntryRegistrationRequest request(
            final CatalogEntryRegistrationRequest.CatalogEntryRegistrationItem... items) {
        return new CatalogEntryRegistrationRequest(requestMetadata(), List.of(items));
    }

    private static CatalogEntryRegistrationRequest.CatalogCollectionMetadata requestMetadata() {
        return new CatalogEntryRegistrationRequest.CatalogCollectionMetadata(
                OBSERVED_AT,
                List.of("https://official.example/catalog"),
                new CatalogEntryRegistrationRequest.CatalogBindingBasis("source"));
    }

    private static CatalogEntryRegistrationRequest.CatalogEntryRegistrationItem item(
            final RegisterCommand command,
            final Map<String, CatalogEntryRegistrationRequest.ArticleObservationMetadata> metadata) {
        return new CatalogEntryRegistrationRequest.CatalogEntryRegistrationItem(
                command,
                metadata == null ? null
                        : new CatalogEntryRegistrationRequest.CatalogEntryMetadata(metadata));
    }

    private static CatalogEntryRegistrationRequest.ArticleObservationMetadata observation(
            final String displayName) {
        return new CatalogEntryRegistrationRequest.ArticleObservationMetadata(
                displayName, null, null, null);
    }
}
