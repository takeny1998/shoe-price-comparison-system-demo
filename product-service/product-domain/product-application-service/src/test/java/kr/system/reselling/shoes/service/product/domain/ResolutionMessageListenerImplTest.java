package kr.system.reselling.shoes.service.product.domain;

import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.ObservationOption;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.Resolution;
import kr.system.reselling.shoes.service.product.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import kr.system.reselling.shoes.service.product.domain.mapper.ProductDataMapper;
import kr.system.reselling.shoes.service.product.domain.mapper.ResolutionProjectionDataMapper;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.ProductIntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration.IntegrationOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProductMessageListener.ReintegrationRequest;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ObservationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProductRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProductOption;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ResolutionMessageListenerImplTest {

    private static final UUID ARTICLE_ID = id(1);
    private static final UUID SIZE_ID = id(2);
    private static final UUID TARGET_ID = id(11);

    private final ResolutionRepository resolutionRepository = mock(ResolutionRepository.class);
    private final ObservationRepository observationRepository = mock(ObservationRepository.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductDataMapper productDataMapper = mock(ProductDataMapper.class);
    private final IntegrationOutboxHelper integrationOutboxHelper = mock(IntegrationOutboxHelper.class);
    private final ResolutionMessageListenerImpl listener = new ResolutionMessageListenerImpl(
            resolutionRepository,
            observationRepository,
            productRepository,
            productDataMapper,
            new ResolutionProjectionDataMapper(),
            integrationOutboxHelper);

    @BeforeEach
    void returnNoProductsByDefault() {
        when(observationRepository.findCurrentByResolutionIdForUpdate(new ResolutionId(ARTICLE_ID)))
                .thenReturn(Map.of());
    }

    @Test
    void projectsCatalogStatusTargetsAndAggregateCounts() {
        final Resolution article = article(null, null, 0, 0, 0, 0);
        when(resolutionRepository.findById(new ResolutionId(ARTICLE_ID)))
                .thenReturn(Optional.of(article));

        listener.onReintegrationRequest(articleRequest(3, 1, 1, 1));

        assertThat(article.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(article.getCandidateCount()).isEqualTo(3);
        assertThat(article.getPendingCount()).isEqualTo(1);
        assertThat(article.getResolvedCount()).isEqualTo(1);
        assertThat(article.getUnresolvedCount()).isEqualTo(1);
        assertThat(((ResolutionVariant.Article) article.getVariant()).catalogEntryId())
                .isEqualTo(new CatalogEntryId(TARGET_ID));
        verify(resolutionRepository).findById(new ResolutionId(ARTICLE_ID));
        verify(resolutionRepository).saveAll(List.of(article));
        verify(observationRepository).findCurrentByResolutionIdForUpdate(new ResolutionId(ARTICLE_ID));
        verifyNoInteractions(productDataMapper, integrationOutboxHelper);
    }

    @Test
    void skipsAnIdenticalProjectionAndPersistsCountOnlyChangesWithoutReintegration() {
        final Resolution article = article(
                ResolutionStatus.RESOLVED, new CatalogEntryId(TARGET_ID), 3, 1, 1, 1);
        when(resolutionRepository.findById(new ResolutionId(ARTICLE_ID)))
                .thenReturn(Optional.of(article));

        listener.onReintegrationRequest(articleRequest(3, 1, 1, 1));
        listener.onReintegrationRequest(articleRequest(4, 1, 2, 1));

        assertThat(article.getCandidateCount()).isEqualTo(4);
        assertThat(article.getResolvedCount()).isEqualTo(2);
        verify(resolutionRepository, times(2)).findById(new ResolutionId(ARTICLE_ID));
        verify(resolutionRepository).saveAll(List.of(article));
        verifyNoInteractions(observationRepository, productRepository, productDataMapper, integrationOutboxHelper);
    }

    @Test
    void statusChangeMapsAllRelatedProductsAndSavesOneBatchWithDeduplicatedResolutionIds() {
        final Resolution article = article(
                ResolutionStatus.RESOLVED, new CatalogEntryId(id(10)), 3, 0, 3, 0);
        final Resolution size = size(
                ResolutionStatus.RESOLVED, List.of(new CatalogEntryId(id(12))), 1, 0, 1, 0);
        final List<Observation> observations = List.of(product(31), product(32), product(33));
        final List<Product> products = observations.stream()
                .map(ResolutionMessageListenerImplTest::aggregate)
                .toList();
        final List<ProductIntegrationEventPayload> payloads = List.of(
                payload(41), payload(42), payload(43));
        when(resolutionRepository.findById(new ResolutionId(ARTICLE_ID)))
                .thenReturn(Optional.of(article));
        when(observationRepository.findCurrentByResolutionIdForUpdate(new ResolutionId(ARTICLE_ID)))
                .thenReturn(currentProducts(products, observations));
        when(resolutionRepository.findAllByIds(List.of(new ResolutionId(SIZE_ID))))
                .thenReturn(List.of(size));
        for (int index = 0; index < observations.size(); index++) {
            final ObservationOption option = observations.get(index).getOptions().getFirst();
            when(productDataMapper.toArticleVariantsByOption(
                    same(observations.get(index)), eq(List.of(article, size))))
                    .thenReturn(Map.of(option.getId(), Set.of(
                            new ArticleVariant(TARGET_ID, id(12)))));
            when(productDataMapper.toIntegrationEventLines(
                    same(products.get(index)), same(observations.get(index))))
                    .thenReturn(List.of());
            when(productDataMapper.toIntegrationEventPayload(
                    same(products.get(index)), same(observations.get(index)), eq(List.of())))
                    .thenReturn(payloads.get(index));
        }

        listener.onReintegrationRequest(articleRequest(
                ResolutionStatus.PENDING, TARGET_ID, 3, 3, 0, 0));

        assertThat(article.getStatus()).isEqualTo(ResolutionStatus.PENDING);
        assertThat(observations).extracting(Observation::getRevision).containsExactly(2L, 2L, 2L);
        verify(resolutionRepository).saveAll(List.of(article));
        verify(resolutionRepository).findAllByIds(List.of(new ResolutionId(SIZE_ID)));
        verify(observationRepository).saveReintegrated(observations);
        verify(productRepository).saveAll(products);
        final ArgumentCaptor<List<ProductIntegrationEventPayload>> payloadCaptor =
                ArgumentCaptor.forClass(List.class);
        verify(integrationOutboxHelper).saveRequestOutboxMessages(payloadCaptor.capture());
        assertThat(payloadCaptor.getValue()).containsExactlyElementsOf(payloads);
        verifyNoMoreInteractions(integrationOutboxHelper);
    }

    @Test
    void laterResolutionMappingFailureDoesNotMutateEarlierObservations() {
        final Resolution article = article(
                ResolutionStatus.RESOLVED, new CatalogEntryId(id(10)), 3, 0, 3, 0);
        final Resolution size = size(
                ResolutionStatus.RESOLVED, List.of(new CatalogEntryId(id(12))), 1, 0, 1, 0);
        final Observation first = product(31);
        final Observation second = product(32);
        when(resolutionRepository.findById(new ResolutionId(ARTICLE_ID))).thenReturn(Optional.of(article));
        when(observationRepository.findCurrentByResolutionIdForUpdate(new ResolutionId(ARTICLE_ID)))
                .thenReturn(currentProducts(
                        List.of(aggregate(first), aggregate(second)), List.of(first, second)));
        when(resolutionRepository.findAllByIds(List.of(new ResolutionId(SIZE_ID))))
                .thenReturn(List.of(size));
        when(productDataMapper.toArticleVariantsByOption(same(first), eq(List.of(article, size))))
                .thenReturn(Map.of(first.getOptions().getFirst().getId(), Set.of(new ArticleVariant(TARGET_ID, id(12)))));
        when(productDataMapper.toArticleVariantsByOption(same(second), eq(List.of(article, size))))
                .thenThrow(new ProductDomainException("missing resolution"));

        assertThatThrownBy(() -> listener.onReintegrationRequest(articleRequest(
                ResolutionStatus.PENDING, TARGET_ID, 3, 3, 0, 0)))
                .isInstanceOf(ProductDomainException.class).hasMessage("missing resolution");
        assertThat(first.getRevision()).isEqualTo(1L);
        verify(observationRepository, never()).saveReintegrated(anyList());
        verify(productRepository, never()).saveAll(anyList());
        verifyNoInteractions(integrationOutboxHelper);
    }

    @Test
    void mappingTargetRemovalReissuesCurrentProductEvenWithEmptyLines() {
        final Resolution article = article(
                ResolutionStatus.RESOLVED, new CatalogEntryId(id(13)), 1, 0, 1, 0);
        final Resolution size = size(
                ResolutionStatus.RESOLVED, List.of(new CatalogEntryId(id(12))), 1, 0, 1, 0);
        final Observation observation = product(34);
        final Product product = aggregate(observation);
        final ProductIntegrationEventPayload payload = payload(44);
        when(resolutionRepository.findById(new ResolutionId(ARTICLE_ID)))
                .thenReturn(Optional.of(article));
        when(observationRepository.findCurrentByResolutionIdForUpdate(new ResolutionId(ARTICLE_ID)))
                .thenReturn(currentProducts(List.of(product), List.of(observation)));
        when(resolutionRepository.findAllByIds(List.of(new ResolutionId(SIZE_ID))))
                .thenReturn(List.of(size));
        when(productDataMapper.toArticleVariantsByOption(same(observation), eq(List.of(article, size))))
                .thenReturn(Map.of(observation.getOptions().getFirst().getId(), Set.of()));
        when(productDataMapper.toIntegrationEventLines(same(product), same(observation)))
                .thenReturn(List.of());
        when(productDataMapper.toIntegrationEventPayload(
                same(product), same(observation), eq(List.of())))
                .thenReturn(payload);

        listener.onReintegrationRequest(articleRequest(
                ResolutionStatus.RESOLVED, null, 2, 0, 2, 0));

        assertThat(observation.getRevision()).isEqualTo(2L);
        verify(resolutionRepository).findById(new ResolutionId(ARTICLE_ID));
        verify(resolutionRepository).saveAll(List.of(article));
        verify(resolutionRepository).findAllByIds(List.of(new ResolutionId(SIZE_ID)));
        verify(observationRepository).findCurrentByResolutionIdForUpdate(new ResolutionId(ARTICLE_ID));
        verify(observationRepository).saveReintegrated(List.of(observation));
        verify(productRepository).saveAll(List.of(product));
        verify(productDataMapper).toArticleVariantsByOption(observation, List.of(article, size));
        verify(productDataMapper).toIntegrationEventLines(product, observation);
        verify(productDataMapper).toIntegrationEventPayload(product, observation, List.of());
        verify(integrationOutboxHelper).saveRequestOutboxMessages(List.of(payload));
    }

    @Test
    void initialPendingProjectionWithoutMappingDoesNotQueryProducts() {
        final Resolution article = article(null, null, 0, 0, 0, 0);
        when(resolutionRepository.findById(new ResolutionId(ARTICLE_ID)))
                .thenReturn(Optional.of(article));

        listener.onReintegrationRequest(articleRequest(
                ResolutionStatus.PENDING, null, 1, 1, 0, 0));

        assertThat(article.getStatus()).isEqualTo(ResolutionStatus.PENDING);
        verify(resolutionRepository).findById(new ResolutionId(ARTICLE_ID));
        verify(resolutionRepository).saveAll(List.of(article));
        verifyNoInteractions(productRepository, productDataMapper, integrationOutboxHelper);
    }

    @Test
    void rejectsWrongLogicalKeyAndArticleSizeTypeChanges() {
        final Resolution article = article(null, null, 0, 0, 0, 0);
        when(resolutionRepository.findById(new ResolutionId(ARTICLE_ID)))
                .thenReturn(Optional.of(article));

        assertThatThrownBy(() -> listener.onReintegrationRequest(articleRequest(
                "ARTICLE", new BindingText("WRONG"), BrandCode.NIKE, TARGET_ID,
                List.of(), 1, 0, 1, 0)))
                .isInstanceOf(ProductDomainException.class)
                .hasMessageContaining("논리 키");
        assertThatThrownBy(() -> listener.onReintegrationRequest(articleRequest(
                "SIZE", new BindingText("ABC123"), null, null,
                List.of(TARGET_ID), 1, 0, 1, 0)))
                .isInstanceOf(ProductDomainException.class)
                .hasMessageContaining("변경은 허용되지 않습니다");
        verify(resolutionRepository, never()).saveAll(anyList());
        verifyNoInteractions(productRepository, productDataMapper, integrationOutboxHelper);
    }

    @Test
    void rejectsSizeProjectionChangingToArticle() {
        final Resolution size = size(null, List.of(), 0, 0, 0, 0);
        when(resolutionRepository.findById(new ResolutionId(SIZE_ID)))
                .thenReturn(Optional.of(size));

        assertThatThrownBy(() -> listener.onReintegrationRequest(new ReintegrationRequest(
                id(22), SIZE_ID, "ARTICLE", new BindingText("270"), BrandCode.NIKE,
                ResolutionStatus.RESOLVED, TARGET_ID, List.of(), 1, 0, 1, 0,
                Instant.parse("2026-10-14T00:00:00Z"))))
                .isInstanceOf(ProductDomainException.class)
                .hasMessageContaining("변경은 허용되지 않습니다");
        verify(resolutionRepository, never()).saveAll(anyList());
        verifyNoInteractions(productRepository, productDataMapper, integrationOutboxHelper);
    }

    @Test
    void rejectsMissingLocalResolution() {
        when(resolutionRepository.findById(new ResolutionId(ARTICLE_ID)))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> listener.onReintegrationRequest(articleRequest(1, 0, 1, 0)))
                .isInstanceOf(ProductDomainException.class)
                .hasMessageContaining("Local Resolution not found");

        verify(resolutionRepository).findById(new ResolutionId(ARTICLE_ID));
        verify(resolutionRepository, never()).saveAll(anyList());
        verifyNoInteractions(productRepository, productDataMapper, integrationOutboxHelper);
    }

    private static ReintegrationRequest articleRequest(
            final long candidates,
            final long pending,
            final long resolved,
            final long unresolved) {
        return articleRequest(ResolutionStatus.RESOLVED, TARGET_ID,
                candidates, pending, resolved, unresolved);
    }

    private static ReintegrationRequest articleRequest(
            final ResolutionStatus status,
            final UUID targetId,
            final long candidates,
            final long pending,
            final long resolved,
            final long unresolved) {
        return articleRequest("ARTICLE", new BindingText("ABC123"), BrandCode.NIKE,
                status, targetId, List.of(), candidates, pending, resolved, unresolved);
    }

    private static ReintegrationRequest articleRequest(
            final String type,
            final BindingText text,
            final BrandCode brandCode,
            final UUID targetId,
            final List<UUID> sizeIds,
            final long candidates,
            final long pending,
            final long resolved,
            final long unresolved) {
        return articleRequest(type, text, brandCode, ResolutionStatus.RESOLVED, targetId,
                sizeIds, candidates, pending, resolved, unresolved);
    }

    private static ReintegrationRequest articleRequest(
            final String type,
            final BindingText text,
            final BrandCode brandCode,
            final ResolutionStatus status,
            final UUID targetId,
            final List<UUID> sizeIds,
            final long candidates,
            final long pending,
            final long resolved,
            final long unresolved) {
        return new ReintegrationRequest(
                id(21), ARTICLE_ID, type, text, brandCode,
                status, targetId, sizeIds,
                candidates, pending, resolved, unresolved,
                Instant.parse("2026-10-14T00:00:00Z"));
    }

    private static Observation product(final long suffix) {
        return Observation.builder()
                .id(new ObservationId(id(suffix)))
                .revision(1L)
                .options(List.of(ObservationOption.builder()
                        .id(new ObservationOptionId(id(suffix + 100)))
                        .articleResolutionId(new ResolutionId(ARTICLE_ID))
                        .sizeResolutionId(new ResolutionId(SIZE_ID))
                        .articleVariants(Set.of(new ArticleVariant(id(10), id(12))))
                        .calculatedPrice(new Money(new java.math.BigDecimal("100000")))
                        .inStock(true)
                        .build()))
                .build();
    }

    private static Product aggregate(final Observation observation) {
        final ObservationOption option = observation.getOptions().getFirst();
        return Product.builder()
                .id(new ProductId(observation.getId().getValue()))
                .marketId(new ProductMarketId("MUSINSA", "M-" + observation.getId().getValue()))
                .tradeType(TradeType.BUYING)
                .options(List.of(new ProductOption(
                        option.getId(), option.getArticleVariants(), option.getCalculatedPrice(), List.of())))
                .build();
    }

    private static Map<Product, Observation> currentProducts(
            final List<Product> products,
            final List<Observation> observations) {
        final Map<Product, Observation> current = new LinkedHashMap<>();
        for (int index = 0; index < products.size(); index++) {
            current.put(products.get(index), observations.get(index));
        }
        return current;
    }

    private static ProductIntegrationEventPayload payload(final long suffix) {
        return ProductIntegrationEventPayload.builder()
                .observationId(id(suffix))
                .marketCode("MUSINSA")
                .marketProductCode("M-" + id(suffix))
                .tradeType(TradeType.BUYING)
                .observedAt(Instant.parse("2026-10-14T00:00:00Z"))
                .validUntil(Instant.parse("2026-10-15T00:00:00Z"))
                .lines(List.of())
                .build();
    }

    private static Resolution article(
            final ResolutionStatus status,
            final CatalogEntryId target,
            final long candidates,
            final long pending,
            final long resolved,
            final long unresolved) {
        return Resolution.builder()
                .id(new ResolutionId(ARTICLE_ID))
                .resolutionText(new BindingText("ABC123"))
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, target))
                .status(status)
                .candidateCount(candidates)
                .pendingCount(pending)
                .resolvedCount(resolved)
                .unresolvedCount(unresolved)
                .build();
    }

    private static Resolution size(
            final ResolutionStatus status,
            final List<CatalogEntryId> targets,
            final long candidates,
            final long pending,
            final long resolved,
            final long unresolved) {
        return Resolution.builder()
                .id(new ResolutionId(SIZE_ID))
                .resolutionText(new BindingText("270"))
                .variant(new ResolutionVariant.Size(targets))
                .status(status)
                .candidateCount(candidates)
                .pendingCount(pending)
                .resolvedCount(resolved)
                .unresolvedCount(unresolved)
                .build();
    }

    private static UUID id(final long suffix) {
        return UUID.fromString("00000000-0000-0000-0000-%012d".formatted(suffix));
    }
}
