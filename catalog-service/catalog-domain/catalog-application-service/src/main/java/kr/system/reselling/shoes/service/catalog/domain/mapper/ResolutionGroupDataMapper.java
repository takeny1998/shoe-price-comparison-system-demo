package kr.system.reselling.shoes.service.catalog.domain.mapper;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ArticleResolutionGroupDetailResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ArticleResolutionGroupSummaryResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionGroupBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionGroupDetailResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionGroupSummaryResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.SizeResolutionGroupDetailResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.SizeResolutionGroupSummaryResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionGroupRepository.ResolutionGroupDetailRow;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionGroupRepository.ResolutionGroupSummaryRow;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ResolutionGroupDataMapper {

    public ResolutionGroupSummaryResult toSummary(final @NonNull ResolutionGroupSummaryRow row) {
        return switch (row.type()) {
            case "ARTICLE" -> new ArticleResolutionGroupSummaryResult(
                    row.resolutionGroupId(), "ARTICLE", row.brandCode(), row.status());
            case "SIZE" -> new SizeResolutionGroupSummaryResult(
                    row.resolutionGroupId(), "SIZE", row.status());
            default -> throw new CatalogDomainException(
                    "ResolutionGroup query returned an invalid group type: " + row.type());
        };
    }

    public @NonNull ResolutionGroupDetailResult toDetail(final @NonNull ResolutionGroupDetailRow row) {
        final List<ResolutionGroupBindingResult> bindings = row.bindings().stream()
                .map(binding -> new ResolutionGroupBindingResult(
                        binding.resolutionId(), binding.catalogBindingId(), binding.catalogEntryId(),
                        binding.binding(), binding.resolutionText(), binding.status()))
                .toList();
        return switch (row.type()) {
            case "ARTICLE" -> new ArticleResolutionGroupDetailResult(
                    row.resolutionGroupId(), "ARTICLE", row.brandCode(), row.status(), bindings);
            case "SIZE" -> new SizeResolutionGroupDetailResult(
                    row.resolutionGroupId(), "SIZE", row.status(), bindings);
            default -> throw new CatalogDomainException(
                    "ResolutionGroup query returned an invalid group type: " + row.type());
        };
    }
}
