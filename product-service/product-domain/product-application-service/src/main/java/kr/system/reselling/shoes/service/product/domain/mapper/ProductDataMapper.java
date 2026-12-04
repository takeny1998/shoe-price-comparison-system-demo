package kr.system.reselling.shoes.service.product.domain.mapper;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.*;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.entity.IntegrationApproval;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.ProfitCalculation;
import kr.system.reselling.shoes.service.product.domain.entity.ObservationOption;
import kr.system.reselling.shoes.service.product.domain.entity.CouponPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.entity.Resolution;
import kr.system.reselling.shoes.service.product.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.product.domain.exception.ProductApplicationException;
import kr.system.reselling.shoes.service.product.domain.event.IntegrationApprovalEvent;
import kr.system.reselling.shoes.service.product.domain.event.ObservationCreatedEvent;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.ProductIntegrationEventLine;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.ProductIntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.ResolutionEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberEventPayload;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProfitCalculationRequest;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProductMessageListener;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService.CreateCommand;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.OptionMetadataCandidate;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ProductMetadata;
import kr.system.reselling.shoes.service.product.domain.valueobject.IncomingIntegration;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.PaymentCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.MinimumAmountCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.TimeCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.TimeRange;
import kr.system.reselling.shoes.service.product.domain.valueobject.DiscountBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.EarningBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.FixedAmount;
import kr.system.reselling.shoes.service.product.domain.valueobject.PercentageAmount;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import static kr.system.reselling.shoes.domain.valueobject.Money.getNullableAmount;

@Component
public class ProductDataMapper {

    public @NonNull MemberEventPayload toMemberEventPayload(
            final @NonNull ProfitCalculationRequest request,
            final @NonNull ProfitCalculation calculation) {
        return new MemberEventPayload(
                request.sagaId(),
                calculation.getId().getValue(),
                calculation.getStatus(),
                Money.getNullableAmount(calculation.getProfit()),
                calculation.getFailureMessages());
    }

    public ProductApplicationService.@NonNull ProfitCalculationFindResult toProfitCalculationFindResult(
            final @NonNull ProfitCalculation calculation) {
        return new ProductApplicationService.ProfitCalculationFindResult(
                calculation.getArticleVariant().articleId(),
                calculation.getArticleVariant().sizeId(),
                calculation.getStatus(),
                getNullableAmount(calculation.getBuyingBasePrice()),
                getNullableAmount(calculation.getBuyingPrice()),
                getNullableAmount(calculation.getSellingPrice()),
                calculation.getAppliedBenefits().stream()
                        .map(benefit -> {
                            final PaymentMethod method = benefit.paymentMethod();
                            return new ProductApplicationService.BenefitResult(
                                    benefit.type(),
                                    benefit.amount().getAmount(),
                                    benefit.referenceCode(),
                                    benefit.promotionName(),
                                    method == null ? null
                                            : new ProductApplicationService.PaymentMethod(
                                                    method.categoryName(), method.providerName()));
                        })
                        .toList());
    }

    public @NonNull ProductMarketId toProductMarketId(
            final @NonNull String marketCode,
            final @NonNull String marketProductCode) {
        return new ProductMarketId(marketCode, marketProductCode);
    }

    public @NonNull ArticleVariant toArticleVariant(final @NonNull UUID articleId, final @NonNull UUID sizeId) {
        return new ArticleVariant(articleId, sizeId);
    }

    public @NonNull Product toProduct(
            final @NonNull CreateCommand command,
            final @NonNull ProductMarketId marketId,
            final @NonNull TradeType tradeType) {
        return Product.builder()
                .marketId(marketId)
                .tradeType(tradeType)
                .brandCode(command.brandCode())
                .build();
    }

    public @NonNull Observation toObservation(
            final @NonNull CreateCommand command,
            final @NonNull ProductId productId,
            final @NonNull List<ObservationOption> options) {
        return Observation.builder()
                .productId(productId)
                .observedAt(command.observedAt())
                .validUntil(command.validUntil())
                .options(options)
                .build();
    }

    public @NonNull TradeType toTradeType(final @NonNull CreateCommand command) {
        if (command.marketProduct() instanceof CreateCommand.MusinsaMarketProductInput) {
            return TradeType.BUYING;
        }
        if (command.marketProduct() instanceof CreateCommand.PoizonMarketProductInput) {
            return TradeType.SELLING;
        }
        throw new ProductApplicationException("Unsupported product input type.");
    }

    public @NonNull List<PaymentMethod> toPaymentMethods(final @NonNull CreateCommand command) {
        if (command.marketProduct() instanceof CreateCommand.MusinsaMarketProductInput musinsa) {
            final List<PaymentMethod> methods = new ArrayList<>(musinsa.paymentPromotions().stream()
                    .map(promotion -> new PaymentMethod(
                            promotion.paymentMethod().categoryName(),
                            promotion.paymentMethod().providerName()))
                    .toList());
            methods.add(new PaymentMethod("무신사머니", null));
            return List.copyOf(methods);
        }
        return List.of();
    }

    public @NonNull List<Promotion> toCollectionPromotions(
            final @NonNull CreateCommand command,
            final @NonNull ProductId productId) {
        final List<Promotion> definitions = new ArrayList<>();
        final BigDecimal ten = BigDecimal.TEN;
        if (command.marketProduct() instanceof CreateCommand.MusinsaMarketProductInput musinsa) {
            for (final CreateCommand.MarketCouponInput coupon : musinsa.coupons()) {
                final PromotionId id = PromotionId.coupon(
                        command.marketCode(), coupon.couponCode());
                final List<PromotionCondition> conditions = new ArrayList<>();
                if (coupon.minPurchaseAmount() != null) {
                    conditions.add(new MinimumAmountCondition(coupon.minPurchaseAmount()));
                }
                if (coupon.startDate() != null || coupon.endDate() != null) {
                    conditions.add(new TimeCondition(new TimeRange(
                            coupon.startDate(), coupon.endDate())));
                }
                final kr.system.reselling.shoes.service.product.domain.valueobject.AmountRule rule = coupon.discountRate() != null
                        ? new PercentageAmount(
                                coupon.discountRate(), coupon.maxDiscountAmount(),
                                new Money(ten))
                        : new FixedAmount(coupon.discountAmount());
                definitions.add(CouponPromotion.builder()
                        .id(id)
                        .name(coupon.couponName() == null
                                ? coupon.couponCode() : coupon.couponName())
                        .conditions(conditions)
                        .benefit(new DiscountBenefit(rule))
                        .build());
            }
            for (final CreateCommand.MarketPaymentPromotionInput payment : musinsa.paymentPromotions()) {
                if (!Boolean.TRUE.equals(payment.isApplicable())) {
                    continue;
                }
                final PromotionId id = PromotionId.payment(
                        command.marketCode(), payment.promotionCode());
                final List<PromotionCondition> conditions = new ArrayList<>();
                conditions.add(new PaymentCondition(new PaymentMethod(
                        payment.paymentMethod().categoryName(),
                        payment.paymentMethod().providerName())));
                if (payment.minAmount() != null) {
                    conditions.add(new MinimumAmountCondition(payment.minAmount()));
                }
                if (payment.startDate() != null || payment.endDate() != null) {
                    conditions.add(new TimeCondition(new TimeRange(
                            payment.startDate(), payment.endDate())));
                }
                definitions.add(kr.system.reselling.shoes.service.product.domain.entity.PaymentPromotion.builder()
                        .id(id)
                        .name(payment.promotionCode())
                        .conditions(conditions)
                        .benefit(new DiscountBenefit(new FixedAmount(payment.discountAmount())))
                        .build());
            }
            if (Money.isPositive(musinsa.additionalEarningAmount())) {
                final PromotionId id = PromotionId.product(
                        command.marketCode(), productId, "additional-earning");
                definitions.add(Promotion.builder()
                        .id(id).name("상품 추가 적립")
                        .benefit(new EarningBenefit(new FixedAmount(musinsa.additionalEarningAmount())))
                        .build());
            }
            if (Money.isPositive(musinsa.extraDiscountAmount())) {
                final PromotionId id = PromotionId.product(
                        command.marketCode(), productId, "extra-discount");
                definitions.add(Promotion.builder()
                        .id(id).name("상품 추가 할인")
                        .benefit(new DiscountBenefit(new FixedAmount(musinsa.extraDiscountAmount())))
                        .build());
            }
        }
        return List.copyOf(definitions);
    }

    public @NonNull List<Resolution> toResolutions(final @NonNull CreateCommand command) {
        final List<Resolution> shells = new ArrayList<>();
        for (final CreateCommand.Option option : command.options()) {
            final Resolution article = Resolution.builder()
                    .resolutionText(new BindingText(option.articleText()))
                    .variant(new ResolutionVariant.Article(command.brandCode(), null))
                    .build();
            if (shells.stream().noneMatch(article::matchesIdentity)) {
                shells.add(article);
            }
            final Resolution size = Resolution.builder()
                    .resolutionText(new BindingText(option.sizeText()))
                    .variant(new ResolutionVariant.Size(List.of()))
                    .build();
            if (shells.stream().noneMatch(size::matchesIdentity)) {
                shells.add(size);
            }
        }
        return List.copyOf(shells);
    }

    public ProductApplicationService.@NonNull CollectionReceipt toCollectionReceipt(
            final @NonNull ObservationCreatedEvent event) {
        final Observation observation = event.getObservation();
        return new ProductApplicationService.CollectionReceipt(
                observation.getProductId().getValue(),
                observation.getId().getValue(),
                observation.getOptions().stream().map(option -> option.getId().getValue()).toList());
    }

    public @NonNull ResolutionEventPayload toResolutionCreatedPayload(
            final @NonNull Resolution resolution) {
        final String type;
        final BrandCode brandCode;
        if (resolution.getVariant() instanceof ResolutionVariant.Article article) {
            type = "ARTICLE";
            brandCode = article.brandCode();
        } else if (resolution.getVariant() instanceof ResolutionVariant.Size) {
            type = "SIZE";
            brandCode = null;
        } else {
            throw new ProductApplicationException("Unsupported Resolution variant.");
        }
        return new ResolutionEventPayload(
                UUID.randomUUID(),
                resolution.getId().getValue(),
                type,
                resolution.getResolutionText().value(),
                brandCode,
                Instant.now());
    }

    public @NonNull ProductIntegrationEventPayload toIntegrationEventPayload(
            final @NonNull Product product,
            final @NonNull Observation observation,
            final @NonNull List<ProductIntegrationEventLine> lines) {

        return ProductIntegrationEventPayload.builder()
                .observationId(observation.getId().getValue())
                .marketCode(product.getMarketId().marketCode())
                .marketProductCode(product.getMarketId().marketProductCode())
                .tradeType(product.getTradeType())
                .revision(observation.getRevision())
                .observedAt(observation.getObservedAt())
                .validUntil(observation.getValidUntil())
                .lines(List.copyOf(lines))
                .build();
    }

    public ProductApplicationService.IntegrationFormResult toIntegrationForm(
            final @NonNull Product product,
            final @NonNull Observation observation,
            final @NonNull List<ProductIntegrationEventLine> lines) {
        return new ProductApplicationService.IntegrationFormResult(
                observation.getId().getValue(),
                observation.getRevision(),
                product.getMarketId().marketCode(),
                product.getMarketId().marketProductCode(),
                product.getTradeType(),
                observation.getObservedAt(),
                observation.getValidUntil(),
                lines.stream()
                        .map(line -> new ProductApplicationService.IntegrationFormLine(
                                line.articleId(),
                                line.sizeIds(),
                                line.sellingPrice(),
                                line.buyingPrice()))
                        .toList());
    }

    public ProductApplicationService.ObservationCreatedResult toCreatedResult(final @NonNull ObservationCreatedEvent event) {
        return ProductApplicationService.ObservationCreatedResult.builder()
                .observationId(event.getObservation().getId().getValue())
                .observedAt(event.getObservation().getObservedAt())
                .createdAt(event.getCreatedAt())
                .build();
    }

    public @NonNull IncomingIntegration toIncomingIntegration(final ProductMessageListener.@NonNull ApprovalRequest approvalRequest) {
        return IncomingIntegration.builder()
                .integrationId(new IntegrationId(approvalRequest.integrationId()))
                .revision(approvalRequest.revision())
                .integrationCreatedAt(approvalRequest.integratedAt())
                .build();
    }

    public @NonNull IntegrationEventPayload toStaleProductIntegrationEventPayload(
            final ProductMessageListener.@NonNull ApprovalRequest request,
            final @NonNull Instant createdAt) {
        return IntegrationEventPayload.builder()
                .integrationId(request.integrationId())
                .observationId(request.observationId())
                .integrationApprovalStatus(IntegrationApprovalStatus.FAILED)
                .failureMessages(List.of(
                        "현재 Observation revision이 아니므로 Integration을 승인할 수 없습니다."))
                .createdAt(createdAt)
                .build();
    }

    public ProductApplicationService.ObservationFindResult toObservationFindResult(
            final @NonNull Product product,
            final @NonNull Observation observation) {
        return ProductApplicationService.ObservationFindResult.builder()
                .observationId(observation.getId().getValue())
                .productId(observation.getProductId().getValue())
                .brandCode(product.getBrandCode())
                .observedAt(observation.getObservedAt())
                .validUntil(observation.getValidUntil())
                .createdAt(observation.getCreatedAt())
                .revision(observation.getRevision())
                .marketProduct(new ProductApplicationService.MarketProductResult(
                        product.getMarketId().marketCode(),
                        product.getMarketId().marketProductCode(),
                        product.getTradeType()))
                .options(observation.getOptions().stream().map(ProductDataMapper::toFindOption).toList())
                .build();
    }

    public @NonNull IntegrationEventPayload toIntegrationEventPayload(final @NonNull IntegrationApprovalEvent event) {
        final IntegrationApproval approval = event.getIntegrationApproval();
        return IntegrationEventPayload.builder()
                .integrationId(approval.getIntegrationId().getValue())
                .observationId(approval.getObservationId().getValue())
                .integrationApprovalStatus(approval.getStatus())
                .failureMessages(event.getFailureMessages())
                .createdAt(event.getCreatedAt())
                .build();
    }

    public @NonNull ObservationOption toObservationOption(final CreateCommand.@NonNull Option option) {
        return ObservationOption.builder()
                .inStock(option.inStock())
                .build();
    }

    public @NonNull Map<ObservationOptionId, Set<ArticleVariant>> toArticleVariantsByOption(
            final @NonNull Observation product,
            final @NonNull List<Resolution> resolutions) {
        final Map<ObservationOptionId, Set<ArticleVariant>> resolved = new LinkedHashMap<>();
        for (final ObservationOption option : product.getOptions()) {
            final Resolution article = findResolution(
                    resolutions, option.getArticleResolutionId());
            final Resolution size = findResolution(
                    resolutions, option.getSizeResolutionId());
            if (!(article.getVariant() instanceof ResolutionVariant.Article)
                    || !(size.getVariant() instanceof ResolutionVariant.Size)) {
                throw new ProductApplicationException(
                        "Observation option Resolution 유형이 올바르지 않습니다.");
            }
            resolved.put(option.getId(), article.resolveArticleVariants(size));
        }
        return resolved;
    }

    public @NonNull List<ProductIntegrationEventLine> toIntegrationEventLines(
            final @NonNull Product product,
            final @NonNull Observation observation) {
        final Map<UUID, Map<BigDecimal, Set<UUID>>> grouped = new TreeMap<>();
        for (final ObservationOption option : observation.getOptions()) {
            if (!Boolean.TRUE.equals(option.getInStock())
                    || option.getCalculatedPrice() == null) {
                continue;
            }
            final BigDecimal price = option.getCalculatedPrice().getAmount();
            for (final ArticleVariant variant : option.getArticleVariants()) {
                grouped.computeIfAbsent(variant.articleId(), ignored -> new TreeMap<>())
                        .computeIfAbsent(price, ignored -> new TreeSet<>())
                        .add(variant.sizeId());
            }
        }

        final List<ProductIntegrationEventLine> lines = new ArrayList<>();
        grouped.forEach((articleId, pricesAndSizes) -> pricesAndSizes.forEach((price, sizeIds) ->
                lines.add(ProductIntegrationEventLine.builder()
                        .articleId(articleId)
                        .sizeIds(List.copyOf(sizeIds))
                        .sellingPrice(product.getTradeType() == TradeType.SELLING ? price : null)
                        .buyingPrice(product.getTradeType() == TradeType.BUYING ? price : null)
                        .build())));
        return List.copyOf(lines);
    }

    private static ProductApplicationService.Option toFindOption(final @NonNull ObservationOption option) {
        return ProductApplicationService.Option.builder()
                .observationOptionId(option.getId().getValue())
                .articleResolutionId(option.getArticleResolutionId().getValue())
                .sizeResolutionId(option.getSizeResolutionId().getValue())
                .calculatedPrice(getNullableAmount(option.getCalculatedPrice()))
                .inStock(option.getInStock())
                .build();
    }

    private static @NonNull Resolution findResolution(
            final @NonNull List<Resolution> resolutions,
            final @NonNull ResolutionId resolutionId) {
        for (final Resolution resolution : resolutions) {
            if (Objects.equals(resolution.getId(), resolutionId)) {
                return resolution;
            }
        }
        throw new ProductApplicationException("Observation option Resolution을 찾을 수 없습니다.");
    }

    public @NonNull CollectionEventPayload toCollectionEventPayload(
            final ProductApplicationService.@NonNull ObservationCreatedResult result) {
        return CollectionEventPayload.builder()
                .observationId(result.observationId())
                .observedAt(result.observedAt())
                .createdAt(result.createdAt())
                .build();
    }

}
