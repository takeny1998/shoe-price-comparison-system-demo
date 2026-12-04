package kr.system.reselling.shoes.service.catalog.domain.mapper;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.CatalogResolutionMessageListener.ResolutionCreatedRequest;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ArticleResolutionDetailFindResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionBindingDetailFindResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionBindingFindResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.SizeResolutionDetailFindResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Comparator;
import java.util.UUID;

@Component
public class ResolutionDataMapper {

    public @NonNull ResolutionBindingDetailFindResult toBindingDetail(
            final @NonNull Resolution resolution,
            final @NonNull UUID resolutionId) {
        final List<ResolutionBindingFindResult> bindings = resolution.getBindings().stream()
                .sorted(Comparator
                        .comparing((ResolutionBinding binding) -> binding.getBindingText().value())
                        .thenComparing(binding -> binding.getCatalogBindingId().getValue()))
                .map(binding -> new ResolutionBindingFindResult(
                        binding.getCatalogBindingId().getValue(),
                        binding.getBindingText().value(),
                        binding.getCatalogEntryId().getValue(),
                        binding.getStatus()))
                .toList();
        return switch (resolution.getVariant()) {
            case ResolutionVariant.Article article -> new ArticleResolutionDetailFindResult(
                    "ARTICLE", resolutionId, article.brandCode(), resolution.getResolutionText().value(), bindings);
            case ResolutionVariant.Size ignored -> new SizeResolutionDetailFindResult(
                    "SIZE", resolutionId, resolution.getResolutionText().value(), bindings);
        };
    }

    public @NonNull Resolution toShellWithoutId(final @NonNull ResolutionCreatedRequest request) {
        if (request == null) {
            throw new CatalogDomainException("Resolution 생성 요청이 올바르지 않습니다.");
        }
        final ResolutionVariant variant = switch (request.resolutionType()) {
            case "ARTICLE" -> new ResolutionVariant.Article(request.brandCode(), null);
            case "SIZE" -> new ResolutionVariant.Size(List.of());
            default -> throw new CatalogDomainException(
                    "지원하지 않는 Resolution 유형입니다: " + request.resolutionType());
        };
        return Resolution.builder()
                .resolutionText(request.resolutionText())
                .variant(variant)
                .build();
    }
}
