package kr.system.reselling.shoes.service.product.domain;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Condition;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.CouponPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.ObservationOption;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.ProfitCalculation;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.entity.Resolution;
import kr.system.reselling.shoes.service.product.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.product.domain.event.ObservationCreatedEvent;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.mapper.ProductDataMapper;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.ProductIntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.catalog.CatalogOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.collection.CollectionOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration.IntegrationOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductCreationResponseMessagePublisher;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CouponGroupRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ObservationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.PaymentMethodRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProductRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProfitCalculationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.PromotionRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ObservationOptionMetadataRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ProductMetadataRepository;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import kr.system.reselling.shoes.service.product.domain.exception.ProfitCalculationNotFoundException;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupPolicy;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupId;
import kr.system.reselling.shoes.service.product.domain.exception.ProductApplicationException;
import kr.system.reselling.shoes.service.product.domain.pricing.MarketPriceResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProductApplicationServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-10-14T09:00:00Z");

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProfitCalculationRepository profitCalculationRepository = mock(ProfitCalculationRepository.class);
    private final ObservationRepository observationRepository = mock(ObservationRepository.class);
    private final ResolutionRepository resolutionRepository = mock(ResolutionRepository.class);
    private final PromotionRepository promotionRepository = mock(PromotionRepository.class);
    private final CouponGroupRepository couponGroupRepository = mock(CouponGroupRepository.class);
    private final PaymentMethodRepository paymentMethodRepository = mock(PaymentMethodRepository.class);
    private final ProductDataMapper productDataMapper = mock(ProductDataMapper.class);
    private final ProductDomainService productDomainService = mock(ProductDomainService.class);
    private final CatalogOutboxHelper catalogOutboxHelper = mock(CatalogOutboxHelper.class);
    private final IntegrationOutboxHelper integrationOutboxHelper = mock(IntegrationOutboxHelper.class);
    private final CollectionOutboxHelper collectionOutboxHelper = mock(CollectionOutboxHelper.class);
    private final ProductCreationResponseMessagePublisher responseMessagePublisher =
            mock(ProductCreationResponseMessagePublisher.class);
    private final ProductMetadataRepository productMetadataRepository = mock(ProductMetadataRepository.class);
    private final ObservationOptionMetadataRepository productOptionMetadataRepository =
            mock(ObservationOptionMetadataRepository.class);

    private final ProductApplicationServiceImpl service = new ProductApplicationServiceImpl(
            productRepository,
            profitCalculationRepository,
            observationRepository,
            resolutionRepository,
            promotionRepository,
            couponGroupRepository,
            paymentMethodRepository,
            productDataMapper,
            productDomainService,
            catalogOutboxHelper,
            integrationOutboxHelper,
            collectionOutboxHelper,
            responseMessagePublisher,
            productMetadataRepository,
            productOptionMetadataRepository);

    @Test
    void collectionPreservesRegisteredCouponDefinitionsAndPersistsOnlyUnregisteredUpdates() {
        final UUID flowId = UUID.randomUUID();
        final ProductApplicationService.CreateCommand.Option option =
                new ProductApplicationService.CreateCommand.Option(
                        "article", "us 9", new Money(new BigDecimal("100000")), true, false);
        final ProductApplicationService.CreateCommand command = musinsaCommand(
                List.of(option), true, true, false);
        final ProductId productId = new ProductId(UUID.randomUUID());
        final Product product = Product.builder()
                .id(productId)
                .marketId(new ProductMarketId("MUSINSA", "M-1"))
                .tradeType(TradeType.BUYING)
                .build();
        final UUID observationOptionId = UUID.randomUUID();
        final Observation observation = Observation.builder()
                .id(new ObservationId(UUID.randomUUID()))
                .productId(productId)
                .observedAt(NOW)
                .validUntil(NOW.plusSeconds(3600))
                .options(List.of(ObservationOption.builder()
                        .id(new ObservationOptionId(observationOptionId))
                        .inStock(true)
                        .build()))
                .build();
        final ObservationCreatedEvent event = ObservationCreatedEvent.builder()
                .observation(observation)
                .createdAt(NOW.plusSeconds(1))
                .build();
        final Promotion policy = mock(Promotion.class);
        final PromotionId policyId = PromotionId.policy("MUSINSA", "GRADE");
        final PromotionId collectedId = PromotionId.coupon("MUSINSA", "SAVE");
        final PromotionId otherRegisteredId = PromotionId.coupon("MUSINSA", "SAVE-OTHER");
        when(policy.getId()).thenReturn(policyId);
        final Promotion collectedDefinition = CouponPromotion.builder()
                .id(collectedId)
                .name("원천 수집 정의")
                .build();
        final PromotionId unregisteredId = PromotionId.coupon("MUSINSA", "UNREGISTERED");
        final Promotion unregisteredDefinition = CouponPromotion.builder()
                .id(unregisteredId)
                .name("신규 원천 정의")
                .build();
        final Promotion centralDefinition = CouponPromotion.builder()
                .id(collectedId)
                .name("중앙 등록 정의")
                .build();
        final Promotion otherCentralDefinition = CouponPromotion.builder()
                .id(otherRegisteredId)
                .name("그룹의 다른 등록 정의")
                .build();
        final List<Promotion> policies = List.of(policy);
        final List<Promotion> collectedDefinitions = List.of(collectedDefinition, unregisteredDefinition);
        final BindingText articleText = new BindingText("ARTICLE");
        final BindingText sizeText = new BindingText("US 9");
        final Resolution article = Resolution.builder()
                .id(new ResolutionId(UUID.randomUUID()))
                .resolutionText(articleText)
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, null))
                .build();
        final Resolution size = Resolution.builder()
                .id(new ResolutionId(UUID.randomUUID()))
                .resolutionText(sizeText)
                .variant(new ResolutionVariant.Size(List.of()))
                .build();
        final CouponGroup group = CouponGroup.builder()
                .id(new CouponGroupId(UUID.randomUUID()))
                .name("중앙 등록 그룹")
                .createdAt(NOW)
                .policy(CouponGroupPolicy.REPLACE)
                .couponId(collectedId)
                .couponId(otherRegisteredId)
                .build();
        final List<CouponGroup> groups = List.of(group);
        final ProductApplicationService.ObservationCreatedResult createdResult =
                new ProductApplicationService.ObservationCreatedResult(
                        observation.getId().getValue(), NOW, NOW.plusSeconds(1));
        final CollectionEventPayload collectionPayload = CollectionEventPayload.builder()
                .observationId(observation.getId().getValue())
                .observedAt(NOW)
                .createdAt(NOW.plusSeconds(1))
                .build();
        final ProductIntegrationEventPayload integrationPayload = ProductIntegrationEventPayload.builder()
                .observationId(observation.getId().getValue())
                .marketCode("MUSINSA")
                .marketProductCode("M-1")
                .tradeType(TradeType.BUYING)
                .observedAt(NOW)
                .validUntil(NOW.plusSeconds(3600))
                .lines(List.of())
                .build();

        when(collectionOutboxHelper.getCompletedCollectionMessageByFlowIdAndOutboxStatus(
                flowId, OutboxStatus.COMPLETED)).thenReturn(Optional.empty());
        when(productDataMapper.toResolutions(command)).thenReturn(List.of(article, size));
        when(resolutionRepository.findAllByKeys(
                BrandCode.NIKE, List.of(articleText), List.of(sizeText)))
                .thenReturn(List.of(article, size));
        when(promotionRepository.findPolicies("MUSINSA")).thenReturn(policies);
        when(productDataMapper.toPaymentMethods(command)).thenReturn(List.of());
        when(productDataMapper.toTradeType(command)).thenReturn(TradeType.BUYING);
        when(productDataMapper.toProduct(command, product.getMarketId(), TradeType.BUYING)).thenReturn(product);
        when(productRepository.findByMarketForUpdate(product.getMarketId(), TradeType.BUYING))
                .thenReturn(Optional.of(product));
        when(productDataMapper.toObservationOption(option)).thenReturn(observation.getOptions().getFirst());
        when(productDataMapper.toObservation(eq(command), eq(productId), anyList())).thenReturn(observation);
        when(productDataMapper.toCollectionReceipt(event)).thenCallRealMethod();
        when(productDataMapper.toCollectionPromotions(command, productId)).thenReturn(collectedDefinitions);
        when(couponGroupRepository.findAll()).thenReturn(groups);
        when(promotionRepository.findAllByIds(Set.of(collectedId, otherRegisteredId)))
                .thenReturn(List.of(centralDefinition, otherCentralDefinition));
        when(productDomainService.eligibleCollectionPromotionIds(
                "MUSINSA", policies, false, true, true, false))
                .thenReturn(List.of(policyId));
        when(productDomainService.acceptCollection(
                eq(product), eq(observation), isNull(), eq(BrandCode.NIKE), anyList(),
                eq(List.of(policy, unregisteredDefinition, centralDefinition, otherCentralDefinition)), eq(groups)))
                .thenReturn(event);
        when(productDataMapper.toCreatedResult(event)).thenReturn(createdResult);
        when(productDataMapper.toCollectionEventPayload(createdResult)).thenReturn(collectionPayload);
        when(productDataMapper.toIntegrationEventLines(product, observation)).thenReturn(List.of());
        when(productDataMapper.toIntegrationEventPayload(product, observation, List.of()))
                .thenReturn(integrationPayload);

        final Optional<ProductApplicationService.CollectionReceipt> result = service.collect(
                new ProductApplicationService.CollectionCommand(flowId, command));

        assertThat(result).contains(new ProductApplicationService.CollectionReceipt(
                productId.getValue(), observation.getId().getValue(),
                List.of(observation.getOptions().getFirst().getId().getValue())));
        verify(productDomainService).acceptCollection(eq(product), eq(observation), isNull(), eq(BrandCode.NIKE),
                eq(List.of(new kr.system.reselling.shoes.service.product.domain.valueobject.ProductOption(
                        observation.getOptions().getFirst().getId(), Set.of(), option.basePrice(),
                        List.of(collectedId, unregisteredId, policyId)))),
                eq(List.of(policy, unregisteredDefinition, centralDefinition, otherCentralDefinition)), eq(groups));
        verify(promotionRepository).saveAll(List.of(unregisteredDefinition));
        verify(productDomainService).eligibleCollectionPromotionIds(
                "MUSINSA", policies, false, true, true, false);
        verify(observationRepository).insert(observation);
        verify(productRepository).save(product);
        verify(integrationOutboxHelper).saveRequestOutboxMessage(
                eq(integrationPayload), eq(OutboxStatus.STARTED), any(UUID.class));
        verify(collectionOutboxHelper).saveResponseOutboxMessage(
                collectionPayload, OutboxStatus.STARTED, flowId);
    }

    @Test
    void missingRegisteredCouponDefinitionStopsCollectionBeforeDomainAndOutboxWrites() {
        final UUID flowId = UUID.randomUUID();
        final ProductApplicationService.CreateCommand command = musinsaCommand(List.of(
                new ProductApplicationService.CreateCommand.Option(
                        "ARTICLE", "270", new Money(new BigDecimal("100000")), true, true)));
        final ProductId productId = new ProductId(UUID.randomUUID());
        final Product product = Product.builder()
                .id(productId)
                .marketId(new ProductMarketId("MUSINSA", "M-1"))
                .tradeType(TradeType.BUYING)
                .build();
        final Observation observation = Observation.builder()
                .id(new ObservationId(UUID.randomUUID()))
                .productId(productId)
                .observedAt(NOW)
                .validUntil(NOW.plusSeconds(3600))
                .build();
        final PromotionId observedId = PromotionId.coupon("MUSINSA", "SAVE");
        final PromotionId missingId = PromotionId.coupon("MUSINSA", "SAVE-OTHER");
        final Promotion collectedDefinition = CouponPromotion.builder()
                .id(observedId)
                .name("원천 수집 정의")
                .build();
        final Promotion centralDefinition = CouponPromotion.builder()
                .id(observedId)
                .name("중앙 등록 정의")
                .build();
        final CouponGroup group = CouponGroup.builder()
                .id(new CouponGroupId(UUID.randomUUID()))
                .name("중앙 등록 그룹")
                .createdAt(NOW)
                .policy(CouponGroupPolicy.REPLACE)
                .couponId(observedId)
                .couponId(missingId)
                .build();
        final List<CouponGroup> groups = List.of(group);

        when(collectionOutboxHelper.getCompletedCollectionMessageByFlowIdAndOutboxStatus(
                flowId, OutboxStatus.COMPLETED)).thenReturn(Optional.empty());
        when(productDataMapper.toResolutions(command)).thenReturn(List.of());
        when(resolutionRepository.findAllByKeys(BrandCode.NIKE, List.of(), List.of()))
                .thenReturn(List.of());
        when(promotionRepository.findPolicies("MUSINSA")).thenReturn(List.of());
        when(productDataMapper.toPaymentMethods(command)).thenReturn(List.of());
        when(productDataMapper.toTradeType(command)).thenReturn(TradeType.BUYING);
        when(productDataMapper.toProduct(command, product.getMarketId(), TradeType.BUYING)).thenReturn(product);
        when(productRepository.findByMarketForUpdate(product.getMarketId(), TradeType.BUYING))
                .thenReturn(Optional.empty());
        when(productDataMapper.toCollectionPromotions(eq(command), any(ProductId.class)))
                .thenReturn(List.of(collectedDefinition));
        when(couponGroupRepository.findAll()).thenReturn(groups);
        when(promotionRepository.findAllByIds(Set.of(observedId, missingId)))
                .thenReturn(List.of(centralDefinition));

        assertThatThrownBy(() -> service.collect(
                new ProductApplicationService.CollectionCommand(flowId, command)))
                .isInstanceOf(ProductApplicationException.class)
                .hasMessage("등록된 CouponGroup의 Promotion 정의를 복원하지 못했습니다.");

        verify(productDomainService, never()).acceptCollection(
                any(), any(), any(), any(), any(), any(), any());
        verify(promotionRepository, never()).saveAll(any());
        verify(observationRepository, never()).insert(any());
        verify(productRepository, never()).insert(any());
        verify(productRepository, never()).save(any());
        verify(catalogOutboxHelper, never()).saveAll(any());
        verify(integrationOutboxHelper, never()).saveRequestOutboxMessage(any(), any(), any());
        verify(collectionOutboxHelper, never()).saveResponseOutboxMessage(any(), any(), any());
    }

    @Test
    void discordDetailUsesPersistedCalculationAndSelectedObservationOptions() {
        final UUID articleId = UUID.randomUUID();
        final UUID sizeId = UUID.randomUUID();
        final ObservationId buyingObservationId = new ObservationId(UUID.randomUUID());
        final ObservationId sellingObservationId = new ObservationId(UUID.randomUUID());
        final ProductId buyingId = new ProductId(UUID.randomUUID());
        final ProductId sellingId = new ProductId(UUID.randomUUID());
        final ObservationOptionId sellingOptionId = new ObservationOptionId(UUID.randomUUID());
        final ProfitCalculation calculation = ProfitCalculation.builder()
                .buyingObservationId(buyingObservationId)
                .sellingObservationId(sellingObservationId)
                .articleVariant(new ArticleVariant(articleId, sizeId))
                .condition(Condition.ALL)
                .build();
        calculation.initialize(NOW);
        calculation.recordResult(
                kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus.COMPLETED,
                new Money(new BigDecimal("100000")),
                new Money(new BigDecimal("95000")),
                new Money(new BigDecimal("120000")),
                List.of(), List.of(sellingOptionId), List.of());
        final Observation buyingObservation = Observation.builder()
                .id(buyingObservationId)
                .productId(buyingId)
                .build();
        final Observation sellingObservation = Observation.builder()
                .id(sellingObservationId)
                .productId(sellingId)
                .build();
        final Product buying = Product.builder()
                .id(buyingId)
                .marketId(new ProductMarketId("MUSINSA", "BUY-1"))
                .tradeType(TradeType.BUYING)
                .build();
        final Product selling = Product.builder()
                .id(sellingId)
                .marketId(new ProductMarketId("POIZON", "SELL-1"))
                .tradeType(TradeType.SELLING)
                .build();
        final ProductApplicationService.ProfitCalculationFindResult persisted =
                new ProductApplicationService.ProfitCalculationFindResult(
                        articleId,
                        sizeId,
                        kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus.COMPLETED,
                        new BigDecimal("100000"),
                        new BigDecimal("95000"),
                        new BigDecimal("120000"),
                        List.of());

        when(profitCalculationRepository.findById(calculation.getId()))
                .thenReturn(Optional.of(calculation));
        when(observationRepository.findById(buyingObservationId))
                .thenReturn(Optional.of(buyingObservation));
        when(observationRepository.findById(sellingObservationId))
                .thenReturn(Optional.of(sellingObservation));
        when(productRepository.findById(buyingId)).thenReturn(Optional.of(buying));
        when(productRepository.findById(sellingId)).thenReturn(Optional.of(selling));
        when(productDataMapper.toProfitCalculationFindResult(calculation)).thenReturn(persisted);
        when(productMetadataRepository.findAllByIds(Set.of(buyingId.getValue(), sellingId.getValue())))
                .thenReturn(List.of());
        when(productOptionMetadataRepository.findAllByObservationOptionIds(
                List.of(sellingOptionId.getValue()))).thenReturn(List.of());

        final ProductApplicationService.DiscordProfitDetail result =
                service.findDiscordProfitDetail(calculation.getId().getValue());

        assertThat(result.calculation()).isSameAs(persisted);
        assertThat(result.buyingProduct().marketId()).isEqualTo(buying.getMarketId());
        assertThat(result.sellingProduct().marketId()).isEqualTo(selling.getMarketId());
        verify(productOptionMetadataRepository)
                .findAllByObservationOptionIds(List.of(sellingOptionId.getValue()));
    }

    @Test
    void discordDetailRejectsFailedSavedCalculationBeforeLookingUpProducts() {
        final ProfitCalculation calculation = ProfitCalculation.builder()
                .articleVariant(new ArticleVariant(UUID.randomUUID(), UUID.randomUUID()))
                .condition(Condition.ALL)
                .build();
        calculation.initialize(NOW);
        calculation.recordResult(
                kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus.FAILED,
                null, null, null, List.of(), List.of(), List.of("옵션 없음"));
        when(profitCalculationRepository.findById(calculation.getId()))
                .thenReturn(Optional.of(calculation));

        assertThatThrownBy(() -> service.findDiscordProfitDetail(calculation.getId().getValue()))
                .isInstanceOf(ProfitCalculationNotFoundException.class);
        verifyNoInteractions(observationRepository, productRepository,
                productMetadataRepository, productOptionMetadataRepository);
    }

    @Test
    void completedCollectionReplayRepublishesItsResponseWithoutMutatingCurrentProducts() {
        final UUID flowId = UUID.randomUUID();
        final CollectionOutboxMessage completed = mock(CollectionOutboxMessage.class);
        when(collectionOutboxHelper.getCompletedCollectionMessageByFlowIdAndOutboxStatus(
                flowId, OutboxStatus.COMPLETED)).thenReturn(Optional.of(completed));

        assertThat(service.collect(new ProductApplicationService.CollectionCommand(
                flowId, musinsaCommand()))).isEmpty();

        verify(responseMessagePublisher).publish(eq(completed), any());
        verifyNoInteractions(
                productRepository, observationRepository, resolutionRepository,
                promotionRepository, couponGroupRepository, paymentMethodRepository,
                productDataMapper, productDomainService, catalogOutboxHelper, integrationOutboxHelper);
    }

    @Test
    void resolutionLookupMapsEachCurrentObservationThroughItsOwningProduct() {
        final UUID articleResolutionId = UUID.randomUUID();
        final ProductId productId = new ProductId(UUID.randomUUID());
        final ProductId secondProductId = new ProductId(UUID.randomUUID());
        final Observation observation = Observation.builder()
                .id(new ObservationId(UUID.randomUUID()))
                .productId(productId)
                .build();
        final Observation secondObservation = Observation.builder()
                .id(new ObservationId(UUID.randomUUID()))
                .productId(secondProductId)
                .build();
        final Product product = Product.builder()
                .id(productId)
                .marketId(new ProductMarketId("POIZON", "P-1"))
                .tradeType(TradeType.SELLING)
                .build();
        final Product secondProduct = Product.builder()
                .id(secondProductId)
                .marketId(new ProductMarketId("POIZON", "P-2"))
                .tradeType(TradeType.SELLING)
                .build();
        final ProductApplicationService.ObservationFindResult expected =
                ProductApplicationService.ObservationFindResult.builder()
                        .observationId(observation.getId().getValue())
                        .productId(productId.getValue())
                        .brandCode(BrandCode.NIKE)
                        .observedAt(NOW)
                        .validUntil(NOW.plusSeconds(3600))
                        .createdAt(NOW)
                        .marketProduct(new ProductApplicationService.MarketProductResult(
                                "POIZON", "P-1", TradeType.SELLING))
                        .options(List.of())
                        .build();
        final ProductApplicationService.ObservationFindResult secondExpected =
                ProductApplicationService.ObservationFindResult.builder()
                        .observationId(secondObservation.getId().getValue())
                        .productId(secondProductId.getValue())
                        .brandCode(BrandCode.NIKE)
                        .observedAt(NOW)
                        .validUntil(NOW.plusSeconds(3600))
                        .createdAt(NOW)
                        .marketProduct(new ProductApplicationService.MarketProductResult(
                                "POIZON", "P-2", TradeType.SELLING))
                        .options(List.of())
                        .build();
        when(observationRepository.findAllCurrentByResolutionIds(
                List.of(new ResolutionId(articleResolutionId))))
                .thenReturn(List.of(observation, secondObservation));
        when(productRepository.findAllByIds(List.of(productId, secondProductId)))
                .thenReturn(List.of(secondProduct, product));
        when(productDataMapper.toObservationFindResult(product, observation)).thenReturn(expected);
        when(productDataMapper.toObservationFindResult(secondProduct, secondObservation))
                .thenReturn(secondExpected);

        assertThat(service.findAllByResolutionIds(List.of(articleResolutionId)))
                .containsExactly(expected, secondExpected);
        verify(productRepository).findAllByIds(List.of(productId, secondProductId));
        verify(productRepository, never()).findById(productId);
    }

    private static ProductApplicationService.CreateCommand musinsaCommand() {
        return musinsaCommand(List.of());
    }

    private static ProductApplicationService.CreateCommand musinsaCommand(
            final List<ProductApplicationService.CreateCommand.Option> options) {
        return musinsaCommand(options, false, false, false);
    }

    private static ProductApplicationService.CreateCommand musinsaCommand(
            final List<ProductApplicationService.CreateCommand.Option> options,
            final boolean limitedDc,
            final boolean outlet,
            final boolean drop) {
        return new ProductApplicationService.CreateCommand(
                "MUSINSA",
                "M-1",
                BrandCode.NIKE,
                true,
                NOW,
                NOW.plusSeconds(3600),
                options,
                new ProductApplicationService.CreateCommand.MusinsaMarketProductInput(
                        limitedDc,
                        outlet,
                        drop,
                        Money.ZERO,
                        Money.ZERO,
                        List.of(),
                        List.of()));
    }
}
