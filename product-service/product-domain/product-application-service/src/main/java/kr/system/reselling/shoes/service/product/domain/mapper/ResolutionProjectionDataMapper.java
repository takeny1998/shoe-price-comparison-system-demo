package kr.system.reselling.shoes.service.product.domain.mapper;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.service.product.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProductMessageListener.ReintegrationRequest;
import org.springframework.stereotype.Component;

@Component
public class ResolutionProjectionDataMapper {
    public @NonNull ResolutionVariant toVariant(final @NonNull ReintegrationRequest request) {
        if ("ARTICLE".equals(request.resolutionType())) {
            return new ResolutionVariant.Article(request.brandCode(),
                    request.articleCatalogEntryId() == null ? null : new CatalogEntryId(request.articleCatalogEntryId()));
        }
        return new ResolutionVariant.Size(request.sizeCatalogEntryIds().stream().map(CatalogEntryId::new).toList());
    }
}
