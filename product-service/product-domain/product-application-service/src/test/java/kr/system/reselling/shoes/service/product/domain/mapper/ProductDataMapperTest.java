package kr.system.reselling.shoes.service.product.domain.mapper;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.BenefitType;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.Condition;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.product.domain.entity.CouponPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.ObservationOption;
import kr.system.reselling.shoes.service.product.domain.entity.PaymentPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.ProfitCalculation;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService.CreateCommand;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService.Option;
import kr.system.reselling.shoes.service.product.domain.pricing.MarketPriceResult;
import kr.system.reselling.shoes.service.product.domain.valueobject.DiscountBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.EarningBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.FixedAmount;
import kr.system.reselling.shoes.service.product.domain.valueobject.PaymentCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.PercentageAmount;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProductOption;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductDataMapperTest {

    private static final Instant NOW = Instant.parse("2026-10-11T00:00:00Z");
    private final ProductDataMapper mapper = new ProductDataMapper();

    @Test
    void createsProductShellWithMarketTradeTypeAndBrandFromCollectionCommand() {
        final ProductMarketId marketId = new ProductMarketId("MUSINSA", "M-1");
        final Product product = mapper.toProduct(
                musinsaCommand(), marketId, TradeType.BUYING);

        assertThat(product.getMarketId()).isSameAs(marketId);
        assertThat(product.getTradeType()).isEqualTo(TradeType.BUYING);
        assertThat(product.getBrandCode()).isEqualTo(BrandCode.NIKE);
        assertThat(product.getId()).isNull();
    }

    @Test
    void doesNotCreateProductMoneyPromotionsFromCollection() {
        final CreateCommand command = musinsaCommand();
        final List<Promotion> result = mapper.toCollectionPromotions(command, new ProductId(UUID.randomUUID()));

        assertThat(result).noneMatch(promotion ->
                promotion instanceof PaymentPromotion
                        && promotion.getBenefit() instanceof EarningBenefit);
    }

    @Test
    void registersMusinsaMoneyAlongsideObservedPaymentMethods() {
        assertThat(mapper.toPaymentMethods(musinsaCommand()))
                .containsExactly(
                        new PaymentMethod("카드", null),
                        new PaymentMethod("무신사머니", null));
    }

    @Test
    void mapsAppliedPromotionResultsByDomainTypeAndPreservesDisplayName() {
        final Promotion coupon = CouponPromotion.builder()
                .id(PromotionId.coupon("MUSINSA", "SAVE"))
                .name("신규 쿠폰")
                .benefit(new DiscountBenefit(new FixedAmount(new Money(new BigDecimal("5000")))))
                .build();
        final Promotion payment = PaymentPromotion.builder()
                .id(PromotionId.payment("MUSINSA", "CARD"))
                .name("카드 할인")
                .condition(new PaymentCondition(
                        new kr.system.reselling.shoes.domain.valueobject.PaymentMethod("카드", null)))
                .benefit(new DiscountBenefit(new FixedAmount(new Money(new BigDecimal("3000")))))
                .build();
        final Product buying = product("MUSINSA", TradeType.BUYING);
        final Product selling = product("POIZON", TradeType.SELLING);
        final ProfitCalculationEvent event = new ProfitCalculationEvent(
                buying, selling, new ArticleVariant(UUID.randomUUID(), UUID.randomUUID()),
                new MarketPriceResult(new Money(new BigDecimal("100000")),
                        new Money(new BigDecimal("92000")),
                        Map.of(coupon, new Money(new BigDecimal("5000")),
                                payment, new Money(new BigDecimal("3000"))),
                        new kr.system.reselling.shoes.domain.valueobject.PaymentMethod("카드", null)),
                new Money(new BigDecimal("120000")), List.of(), NOW, List.of());

        final ProductApplicationService.ProfitCalculationFindResult result =
                mapper.toProfitCalculationFindResult(ProfitCalculation.fromEvent(event, Condition.ALL));

        assertThat(result.status()).isEqualTo(ProfitCalculationStatus.COMPLETED);
        assertThat(result.buyingPrice()).isEqualByComparingTo("92000");
        assertThat(result.benefits()).anySatisfy(benefit -> {
            assertThat(benefit.type()).isEqualTo(BenefitType.COUPON_DISCOUNT);
            assertThat(benefit.amount()).isEqualByComparingTo("5000");
            assertThat(benefit.referenceCode()).isEqualTo("SAVE");
            assertThat(benefit.promotionName()).isEqualTo("신규 쿠폰");
        });
        assertThat(result.benefits()).anySatisfy(benefit -> {
            assertThat(benefit.type()).isEqualTo(BenefitType.PAYMENT_DISCOUNT);
            assertThat(benefit.amount()).isEqualByComparingTo("3000");
            assertThat(benefit.referenceCode()).isEqualTo("CARD");
            assertThat(benefit.promotionName()).isEqualTo("카드 할인");
            assertThat(benefit.paymentMethod().categoryName()).isEqualTo("카드");
        });
    }

    @Test
    void integrationLinesUseCurrentOptionVariantsAndObservationStockAndPrice() {
        final UUID articleId = UUID.randomUUID();
        final UUID firstSize = UUID.randomUUID();
        final UUID secondSize = UUID.randomUUID();
        final ObservationOptionId firstId = new ObservationOptionId(UUID.randomUUID());
        final ObservationOptionId secondId = new ObservationOptionId(UUID.randomUUID());
        final Product product = Product.builder()
                .id(new ProductId(UUID.randomUUID()))
                .marketId(new ProductMarketId("MUSINSA", "M-1"))
                .tradeType(TradeType.BUYING)
                .build();
        final Observation observation = Observation.builder()
                .id(new ObservationId(UUID.randomUUID()))
                .productId(product.getId())
                .options(List.of(
                        observedOption(firstId, "99000", true,
                                Set.of(new ArticleVariant(articleId, firstSize))),
                        observedOption(secondId, "98000", false,
                                Set.of(new ArticleVariant(articleId, secondSize)))))
                .build();

        final var lines = mapper.toIntegrationEventLines(product, observation);

        assertThat(lines).singleElement().satisfies(line -> {
            assertThat(line.articleId()).isEqualTo(articleId);
            assertThat(line.sizeIds()).containsExactly(firstSize);
            assertThat(line.buyingPrice()).isEqualByComparingTo("99000");
            assertThat(line.sellingPrice()).isNull();
        });
    }

    @Test
    void historicalObservationResultUsesItsRevisionAndOmitsBenefitSnapshots() {
        final Product product = Product.builder()
                .id(new ProductId(UUID.randomUUID()))
                .marketId(new ProductMarketId("POIZON", "P-1"))
                .tradeType(TradeType.SELLING)
                .brandCode(BrandCode.NIKE)
                .build();
        final Observation observation = Observation.builder()
                .id(new ObservationId(UUID.randomUUID()))
                .productId(product.getId())
                .observedAt(NOW)
                .validUntil(NOW.plusSeconds(3600))
                .createdAt(NOW.plusSeconds(1))
                .revision(7L)
                .options(List.of())
                .build();

        final ProductApplicationService.ObservationFindResult result =
                mapper.toObservationFindResult(product, observation);

        assertThat(result.revision()).isEqualTo(7L);
        assertThat(result.observedAt()).isEqualTo(NOW);
        assertThat(result.marketProduct().marketCode()).isEqualTo("POIZON");
        assertThat(result.marketProduct().tradeType()).isEqualTo(TradeType.SELLING);
        assertThat(result.options()).isEmpty();
    }

    private static CreateCommand musinsaCommand() {
        final CreateCommand.Option option = new CreateCommand.Option(
                "ARTICLE", "270", new Money(new BigDecimal("100000")), true, null);
        final CreateCommand.MarketCouponInput coupon = new CreateCommand.MarketCouponInput(
                "SAVE", "이름", new BigDecimal("10"), null,
                new Money(new BigDecimal("5000")),
                new Money(new BigDecimal("50000")), NOW, NOW.plusSeconds(100));
        final CreateCommand.MarketPaymentPromotionInput inactivePayment =
                new CreateCommand.MarketPaymentPromotionInput(
                        "NOT_APPLICABLE",
                        new ProductApplicationService.PaymentMethod("카드", null),
                        new Money(new BigDecimal("1000")), null, false, null, null);
        final CreateCommand.MusinsaMarketProductInput input =
                new CreateCommand.MusinsaMarketProductInput(
                        false, false, false,
                        Money.ZERO, Money.ZERO,
                        List.of(coupon), List.of(inactivePayment));
        return new CreateCommand(
                "MUSINSA", "M-1", BrandCode.NIKE, true, NOW,
                NOW.plusSeconds(3600), List.of(option), input);
    }

    private static Product product(final String marketCode, final TradeType tradeType) {
        return Product.builder()
                .id(new ProductId(UUID.randomUUID()))
                .marketId(new ProductMarketId(marketCode, "PRODUCT"))
                .tradeType(tradeType)
                .build();
    }

    private static ObservationOption observedOption(
            final ObservationOptionId id,
            final String calculatedPrice,
            final boolean inStock,
            final Set<ArticleVariant> articleVariants) {
        return ObservationOption.builder()
                .id(id)
                .articleResolutionId(new ResolutionId(UUID.randomUUID()))
                .sizeResolutionId(new ResolutionId(UUID.randomUUID()))
                .articleVariants(articleVariants)
                .calculatedPrice(new Money(new BigDecimal(calculatedPrice)))
                .inStock(inStock)
                .build();
    }
}
