package kr.system.reselling.shoes.service.catalog.application;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.CatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata.ArticleBindingMetadata;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class CatalogRestDataMapper {

    public List<ArticleBindingMetadata> toMetadata(
            final @NonNull List<CatalogBindingResult> catalogBindings,
            final CatalogEntryRegistrationRequest.@Nullable CatalogEntryMetadata requestMetadata,
            final CatalogEntryRegistrationRequest.@Nullable CatalogCollectionMetadata collectionMetadata) {
        if (collectionMetadata == null
                || collectionMetadata.timestamp() == null
                || requestMetadata == null
                || requestMetadata.bindings() == null
                || requestMetadata.bindings().isEmpty()) {
            return List.of();
        }

        final List<ArticleBindingMetadata> metadataList = new ArrayList<>();
        for (final CatalogBindingResult binding : catalogBindings) {
            final CatalogEntryRegistrationRequest.ArticleObservationMetadata metadata =
                    requestMetadata.bindings().get(binding.binding());
            if (metadata == null) {
                continue;
            }

            final BigDecimal priceAmount;
            final String priceCurrency;
            if (metadata.price() == null) {
                priceAmount = null;
                priceCurrency = null;
            } else {
                priceAmount = metadata.price().amount();
                priceCurrency = metadata.price().currency();
            }

            metadataList.add(ArticleBindingMetadata.builder()
                    .catalogBindingId(binding.catalogBindingId())
                    .displayName(metadata.displayName())
                    .thumbnailUrl(metadata.thumbnailUrl())
                    .detailUrl(metadata.detailUrl())
                    .priceAmount(priceAmount)
                    .priceCurrency(priceCurrency)
                    .observedAt(collectionMetadata.timestamp())
                    .build());
        }

        return List.copyOf(metadataList);
    }

}
