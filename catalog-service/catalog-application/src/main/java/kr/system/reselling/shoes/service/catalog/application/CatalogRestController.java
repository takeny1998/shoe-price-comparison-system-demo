package kr.system.reselling.shoes.service.catalog.application;

import org.jspecify.annotations.NonNull;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.CatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata.ArticleBindingMetadata;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping
public class CatalogRestController {

    public static final String METADATA_MEDIA_TYPE =
            "application/vnd.shoes.catalog-binding-metadata+json";

    private final CatalogApplicationService catalogApplicationService;

    private final CatalogRestDataMapper catalogRestDataMapper;


    @PostMapping(
            value = "/catalog-entries",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CatalogEntryRegistrationResponse> registerCatalogEntries(
            @Valid @RequestBody final @NonNull CatalogEntryRegistrationRequest request) {
        int registered = 0;
        int noOp = 0;
        int failed = 0;

        for (final CatalogEntryRegistrationRequest.CatalogEntryRegistrationItem item : request.entries()) {
            try {
                final CatalogApplicationService.RegisterResult result =
                        catalogApplicationService.registerEntry(
                                item.request());

                if (item.request().variant()
                        == CatalogApplicationService.RegisterCommand.Variant.ARTICLE) {
                    try {
                        final List<ArticleBindingMetadata> metadata =
                                catalogRestDataMapper.toMetadata(
                                        result.bindings(),
                                        item._metadata(),
                                        request._metadata());
                        if (!metadata.isEmpty()) {
                            catalogApplicationService.saveBindingMetadata(metadata);
                        }
                    } catch (RuntimeException exception) {
                        log.warn(
                                "Catalog Binding Metadata 저장에 실패했습니다. catalogEntryId={}",
                                result.catalogEntryId(),
                                exception);
                    }
                }

                if (result.addedBindingIds().isEmpty()) {
                    noOp++;
                } else {
                    registered++;
                }
            } catch (ConstraintViolationException
                     | CatalogDomainException exception) {
                failed++;
            }
        }
        return ResponseEntity.ok(
                new CatalogEntryRegistrationResponse(registered, noOp, failed));
    }

    @GetMapping(
            value = "/catalog-entries/{catalogEntryId}/bindings",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CatalogBindingResult>> findBindings(
            @PathVariable final @NonNull UUID catalogEntryId) {
        return ResponseEntity.ok(
                catalogApplicationService.findBindings(catalogEntryId));
    }

    @PatchMapping(
            value = "/catalog-entries/{catalogEntryId}/bindings",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CatalogApplicationService.CatalogBindingTransferResult>
            transferBindings(
                    @PathVariable("catalogEntryId")
                    final @NonNull UUID sourceCatalogEntryId,
                    @RequestBody
                    final CatalogApplicationService.@NonNull TransferBindingsCommand request) {
        final CatalogApplicationService.TransferBindingsCommand command =
                request.toBuilder()
                        .sourceCatalogEntryId(sourceCatalogEntryId)
                        .build();

        final CatalogApplicationService.CatalogBindingTransferResult result =
                catalogApplicationService.transferBindings(command);
        return ResponseEntity.ok(result);
    }

    @GetMapping(
            value = "/catalog-bindings",
            params = "catalogEntryId",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CatalogBindingResult>> findByCatalogEntry(
            @RequestParam final @NonNull UUID catalogEntryId) {
        return ResponseEntity.ok(
                catalogApplicationService.findBindings(catalogEntryId));
    }

    @GetMapping(
            value = "/catalog-bindings",
            params = "ids",
            headers = "Accept=" + METADATA_MEDIA_TYPE,
            produces = METADATA_MEDIA_TYPE)
    public ResponseEntity<List<ArticleBindingMetadata>> findAllMetadata(
            @RequestParam final @NonNull Set<UUID> ids) {
        final List<ArticleBindingMetadata> metadata =
                catalogApplicationService.findAllBindingMetadata(ids);
        return ResponseEntity.ok()
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT)
                .body(metadata);
    }

    @GetMapping(
            value = "/catalog-bindings/{catalogBindingId}",
            headers = "Accept=" + METADATA_MEDIA_TYPE,
            produces = METADATA_MEDIA_TYPE)
    public ResponseEntity<ArticleBindingMetadata> findMetadata(
            @PathVariable final @NonNull UUID catalogBindingId) {
        return catalogApplicationService.findBindingMetadata(catalogBindingId)
                .map(response -> ResponseEntity.ok()
                        .header(HttpHeaders.VARY, HttpHeaders.ACCEPT)
                        .body(response))
                .orElseGet(() -> ResponseEntity.notFound()
                        .header(HttpHeaders.VARY, HttpHeaders.ACCEPT)
                        .build());
    }
}
