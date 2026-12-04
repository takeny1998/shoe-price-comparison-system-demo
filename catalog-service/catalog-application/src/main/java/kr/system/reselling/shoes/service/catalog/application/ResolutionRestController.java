package kr.system.reselling.shoes.service.catalog.application;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.pagination.PageQuery;
import kr.system.reselling.shoes.domain.pagination.PageResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.BindingDecisionCommand;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionBindingDetailFindResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.BindingDecisionResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionQueryType;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionGroupDetailResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionGroupSummaryResult;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping
public class ResolutionRestController {

    private final CatalogApplicationService catalogApplicationService;

    @GetMapping(
            value = "/resolutions",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PageResult<? extends CatalogApplicationService.ResolutionFindResult>>
            findResolutions(
                    @RequestParam(defaultValue = "ALL")
                    final CatalogApplicationService.@NonNull ResolutionQueryType type,
                    @RequestParam(defaultValue = "0")
                    final int page,
                    @RequestParam(defaultValue = "50")
                    final int size) {
        return ResponseEntity.ok()
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT)
                .body(catalogApplicationService.findResolutions(
                        type,
                        new PageQuery(page, size)));
    }

    @GetMapping(
            value = "/resolutions/{resolutionId}/bindings",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResolutionBindingDetailFindResult> findBindings(
            @PathVariable final @NonNull UUID resolutionId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT)
                .body(catalogApplicationService.findResolutionBindings(resolutionId));
    }

    @PatchMapping(
            value = "/resolutions/{resolutionId}/bindings/{catalogBindingId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BindingDecisionResult> decideBinding(
            @PathVariable final @NonNull UUID resolutionId,
            @PathVariable final @NonNull UUID catalogBindingId,
            @Valid @RequestBody final @NonNull BindingDecisionRequest request) {
        final BindingDecisionCommand command = new BindingDecisionCommand(
                resolutionId,
                catalogBindingId,
                request.status());
        return ResponseEntity.ok(
                catalogApplicationService.decideBinding(command));
    }

    @GetMapping(
            value = "/resolution-groups",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PageResult<? extends ResolutionGroupSummaryResult>>
            findResolutionGroups(
                    @RequestParam(defaultValue = "ALL")
                    final @NonNull ResolutionQueryType type,
                    @RequestParam(required = false)
                    final @Nullable ResolutionGroupStatus status,
                    @RequestParam(defaultValue = "0")
                    final int page,
                    @RequestParam(defaultValue = "50")
                    final int size) {
        return ResponseEntity.ok(catalogApplicationService.findResolutionGroups(
                type,
                status,
                new PageQuery(page, size)));
    }

    @GetMapping(
            value = "/resolution-groups/{resolutionGroupId}",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResolutionGroupDetailResult> findResolutionGroup(
            @PathVariable final @NonNull UUID resolutionGroupId) {
        return ResponseEntity.ok(catalogApplicationService.findResolutionGroup(
                resolutionGroupId));
    }
}
