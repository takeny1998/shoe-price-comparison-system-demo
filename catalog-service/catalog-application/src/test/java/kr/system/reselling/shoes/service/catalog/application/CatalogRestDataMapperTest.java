package kr.system.reselling.shoes.service.catalog.application;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ArticleCatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.CatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata.ArticleBindingMetadata;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogRestDataMapperTest {

    private final CatalogRestDataMapper mapper = new CatalogRestDataMapper();

    @Test
    void mapsMetadataByCanonicalBindingIdentityAndSkipsMissingValues() {
        final Instant observedAt = Instant.parse("2026-10-02T12:00:00Z");
        final UUID firstBindingId = UUID.randomUUID();
        final UUID secondBindingId = UUID.randomUUID();
        final UUID entryId = UUID.randomUUID();
        final List<CatalogBindingResult> catalogBindings = List.of(
                new ArticleCatalogBindingResult(
                        firstBindingId, entryId, "ARTICLE", BrandCode.NIKE, "A-1"),
                new ArticleCatalogBindingResult(
                        secondBindingId, entryId, "ARTICLE", BrandCode.NIKE, "A-2"));
        final var priced = new CatalogEntryRegistrationRequest.ArticleObservationMetadata(
                "Observed name",
                "https://official.example/image.jpg",
                "https://official.example/article",
                new CatalogEntryRegistrationRequest.ObservedPrice(
                        BigDecimal.valueOf(139000), "KRW"));
        final var unpriced = new CatalogEntryRegistrationRequest.ArticleObservationMetadata(
                null, null, null, null);
        final var requestMetadata = new CatalogEntryRegistrationRequest.CatalogEntryMetadata(
                Map.of("A-1", priced, "A-2", unpriced, "NOT-REGISTERED", priced));
        final var collectionMetadata = new CatalogEntryRegistrationRequest.CatalogCollectionMetadata(
                observedAt, null, null);

        final List<ArticleBindingMetadata> result = mapper.toMetadata(
                catalogBindings, requestMetadata, collectionMetadata);

        assertThat(result).containsExactly(
                ArticleBindingMetadata.builder()
                        .catalogBindingId(firstBindingId)
                        .displayName("Observed name")
                        .thumbnailUrl("https://official.example/image.jpg")
                        .detailUrl("https://official.example/article")
                        .priceAmount(BigDecimal.valueOf(139000))
                        .priceCurrency("KRW")
                        .observedAt(observedAt)
                        .build(),
                ArticleBindingMetadata.builder()
                        .catalogBindingId(secondBindingId)
                        .observedAt(observedAt)
                        .build());
    }

    @Test
    void returnsEmptyWhenCollectionTimestampOrRequestMetadataIsUnavailable() {
        final List<CatalogBindingResult> catalogBindings = List.of(
                new ArticleCatalogBindingResult(
                        UUID.randomUUID(), UUID.randomUUID(), "ARTICLE", BrandCode.NIKE, "A-1"));
        final var requestMetadata = new CatalogEntryRegistrationRequest.CatalogEntryMetadata(
                Map.of("A-1", new CatalogEntryRegistrationRequest.ArticleObservationMetadata(
                        null, null, null, null)));
        final var collectionMetadata = new CatalogEntryRegistrationRequest.CatalogCollectionMetadata(
                null, null, null);
        final var validCollectionMetadata = new CatalogEntryRegistrationRequest.CatalogCollectionMetadata(
                Instant.parse("2026-10-02T12:00:00Z"), null, null);

        assertThat(mapper.toMetadata(catalogBindings, requestMetadata, collectionMetadata))
                .isEmpty();
        assertThat(mapper.toMetadata(catalogBindings, requestMetadata, null)).isEmpty();
        assertThat(mapper.toMetadata(catalogBindings, null, validCollectionMetadata)).isEmpty();
        assertThat(mapper.toMetadata(
                catalogBindings,
                new CatalogEntryRegistrationRequest.CatalogEntryMetadata(null),
                validCollectionMetadata)).isEmpty();
        assertThat(mapper.toMetadata(
                catalogBindings,
                new CatalogEntryRegistrationRequest.CatalogEntryMetadata(Map.of()),
                validCollectionMetadata)).isEmpty();
    }
}
