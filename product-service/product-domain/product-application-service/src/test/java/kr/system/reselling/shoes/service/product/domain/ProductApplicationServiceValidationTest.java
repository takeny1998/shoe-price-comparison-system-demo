package kr.system.reselling.shoes.service.product.domain;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ProductApplicationServiceValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validatesSupportedMarketAndVariantCombinations() {
        assertThat(validator.validate(validCreateCommand(true))).isEmpty();
        assertThat(validator.validate(poizonCommand(null))).isEmpty();

        final var mismatchedInput = ProductApplicationService.CreateCommand.builder()
                .marketCode("MUSINSA").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(true).observedAt(NOW).validUntil(NOW.plusSeconds(60)).options(List.of())
                .marketProduct(new ProductApplicationService.CreateCommand.PoizonMarketProductInput()).build();
        assertThat(validator.validate(mismatchedInput))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("validMarketProductInput");

        final var unsupportedMarket = ProductApplicationService.CreateCommand.builder()
                .marketCode("OTHER").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(true).observedAt(NOW).validUntil(NOW.plusSeconds(60)).options(List.of())
                .marketProduct(musinsa(List.of(), List.of())).build();
        assertThat(validator.validate(unsupportedMarket))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("validMarketProductInput");
    }

    @Test
    void rejectsDuplicateBenefitIdsAndReversedPromotionDates() {
        final Instant start = NOW.plusSeconds(60);
        final Instant end = NOW;
        final var command = musinsaCommand(
                List.of(coupon("C-1"), coupon("C-1")),
                List.of(promotion("P-1", start, end), promotion("P-1", null, null)));

        final Set<ConstraintViolation<ProductApplicationService.CreateCommand>> violations =
                validator.validate(command);
        assertThat(violations)
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains(
                        "marketProduct.validBenefitInputs",
                        "marketProduct.paymentPromotions[0].validPromotionValues");

        final var duplicatePromotions = musinsaCommand(
                List.of(coupon("C-1")),
                List.of(promotion("P-1", null, null), promotion("P-1", null, null)));
        assertThat(validator.validate(duplicatePromotions))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("marketProduct.validBenefitInputs");
    }

    @Test
    void allowsMultipleCouponCandidatesWithNullableDiscountFields() {
        final var command = musinsaCommand(
                List.of(coupon("C-1"), coupon("C-2")),
                List.of());

        assertThat(validator.validate(command)).isEmpty();
    }

    @Test
    void validatesCouponInputDefinitionsAtTheBeanValidationBoundary() {
        final List<ProductApplicationService.CreateCommand.MarketCouponInput> invalidCoupons = List.of(
                couponInput("MISSING", null, null, null, null, null, null),
                couponInput("BOTH", new BigDecimal("6"), money("1000"), money("12000"), null, null, null),
                couponInput("NEGATIVE-RATE", new BigDecimal("-1"), null, money("12000"), null, null, null),
                couponInput("RATE-OVER-100", new BigDecimal("100.1"), null, money("12000"), null, null, null),
                couponInput("RATE-SCALE", new BigDecimal("6.1234567"), null, money("12000"), null, null, null),
                couponInput("RATE-WITHOUT-CAP", new BigDecimal("6"), null, null, null, null, null),
                couponInput("NEGATIVE-AMOUNT", null, money("-1"), null, null, null, null),
                couponInput("NEGATIVE-CAP", new BigDecimal("6"), null, money("-1"), null, null, null),
                couponInput("NEGATIVE-MINIMUM", null, money("1000"), null, money("-1"), null, null),
                couponInput("REVERSED-DATES", null, money("1000"), null, null,
                        NOW.plusSeconds(60), NOW));

        for (final var coupon : invalidCoupons) {
            final String expectedPath = switch (coupon.couponCode()) {
                case "NEGATIVE-RATE", "RATE-OVER-100", "RATE-SCALE" -> "marketProduct.coupons[0].discountRate";
                default -> "marketProduct.coupons[0].validDiscountDefinition";
            };
            assertThat(validator.validate(musinsaCommand(List.of(coupon), List.of())))
                    .as("invalid coupon %s should fail Bean Validation", coupon.couponCode())
                    .extracting(violation -> violation.getPropertyPath().toString())
                    .contains(expectedPath);
        }

        final var validFixed = couponInput(
                "FIXED", null, money("1000"), null, money("5000"), NOW, NOW.plusSeconds(60));
        assertThat(validator.validate(musinsaCommand(List.of(validFixed), List.of()))).isEmpty();
    }

    @Test
    void couponNameIsOptionalAndLimitedToPersistenceLength() {
        for (final String name : java.util.Arrays.asList(
                null, "", "쿠폰명", "가".repeat(1024))) {

            final var input =
                    ProductApplicationService.CreateCommand.MarketCouponInput.builder()
                            .couponCode("C-NAME")
                            .couponName(name)
                            .discountAmount(money("1000"))
                            .build();

            assertThat(validator.validate(input)).isEmpty();
        }

        final var oversized =
                ProductApplicationService.CreateCommand.MarketCouponInput.builder()
                        .couponCode("C-NAME")
                        .couponName("가".repeat(1025))
                        .discountAmount(money("1000"))
                        .build();

        assertThat(validator.validate(oversized))
                .anyMatch(violation ->
                        "couponName".equals(violation.getPropertyPath().toString()));
    }

    @Test
    void rejectsNegativeOptionBasePrice() {
        final var command = ProductApplicationService.CreateCommand.builder()
                .marketCode("MUSINSA").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(true).observedAt(NOW).validUntil(NOW.plusSeconds(60))
                .options(List.of(ProductApplicationService.CreateCommand.Option.builder()
                        .articleText("A-1").sizeText("270").basePrice(money("-1")).inStock(true).build()))
                .marketProduct(musinsa(List.of(), List.of(
                        ProductApplicationService.CreateCommand.MarketPaymentPromotionInput.builder()
                                .promotionCode("P-1")
                                .paymentMethod(paymentMethod("CARD"))
                                .discountAmount(money("0"))
                                .isApplicable(true)
                                .build())))
                .build();

        assertThat(validator.validate(command))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("options[0].validBasePrice");
    }

    @Test
    void requiresMusinsaPriceButAllowsMissingPoizonPrice() {
        final var option = ProductApplicationService.CreateCommand.Option.builder()
                .articleText("A-1").sizeText("270").basePrice(null).inStock(true).build();
        final var musinsa = ProductApplicationService.CreateCommand.builder()
                .marketCode("MUSINSA").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(true).observedAt(NOW).validUntil(NOW.plusSeconds(60))
                .options(List.of(option)).marketProduct(musinsa(List.of(), List.of())).build();
        final var poizon = ProductApplicationService.CreateCommand.builder()
                .marketCode("POIZON").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(true).observedAt(NOW).validUntil(NOW.plusSeconds(60))
                .options(List.of(option))
                .marketProduct(new ProductApplicationService.CreateCommand.PoizonMarketProductInput()).build();
        assertThat(validator.validate(musinsa))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("validMarketProductInput");
        assertThat(validator.validate(poizon)).isEmpty();
    }

    @Test
    void rejectsNegativeBenefitAmounts() {
        final var command = ProductApplicationService.CreateCommand.builder()
                .marketCode("MUSINSA").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(true).observedAt(NOW).validUntil(NOW.plusSeconds(60))
                .options(List.of())
                .marketProduct(ProductApplicationService.CreateCommand.MusinsaMarketProductInput.builder()
                        .isLimitedDc(false).isOutlet(false).isDrop(false)
                        .additionalEarningAmount(money("-1"))
                        .extraDiscountAmount(money("0"))
                        .coupons(List.of()).paymentPromotions(List.of()).build())
                .build();

        assertThat(validator.validate(command))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("marketProduct.validAdditionalEarningAmount");

        final var negativeExtraDiscount = ProductApplicationService.CreateCommand.builder()
                .marketCode("MUSINSA").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(true).observedAt(NOW).validUntil(NOW.plusSeconds(60))
                .options(List.of())
                .marketProduct(ProductApplicationService.CreateCommand.MusinsaMarketProductInput.builder()
                        .isLimitedDc(false).isOutlet(false).isDrop(false)
                        .additionalEarningAmount(money("0"))
                        .extraDiscountAmount(money("-1"))
                        .coupons(List.of()).paymentPromotions(List.of()).build())
                .build();

        assertThat(validator.validate(negativeExtraDiscount))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("marketProduct.validExtraDiscountAmount");
    }

    private static ProductApplicationService.CreateCommand validCreateCommand(final Boolean inStock) {
        return ProductApplicationService.CreateCommand.builder()
                .marketCode("MUSINSA").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(inStock).observedAt(NOW).validUntil(NOW.plusSeconds(60))
                .options(List.of()).marketProduct(musinsa(List.of(), List.of())).build();
    }

    private static ProductApplicationService.CreateCommand poizonCommand(final Money basePrice) {
        return ProductApplicationService.CreateCommand.builder()
                .marketCode("POIZON").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(true).observedAt(NOW).validUntil(NOW.plusSeconds(60))
                .options(basePrice == null ? List.of() : List.of(
                        ProductApplicationService.CreateCommand.Option.builder()
                                .articleText("A-1").sizeText("270").basePrice(basePrice)
                                .inStock(true).build()))
                .marketProduct(new ProductApplicationService.CreateCommand.PoizonMarketProductInput())
                .build();
    }

    private static ProductApplicationService.CreateCommand musinsaCommand(
            final List<ProductApplicationService.CreateCommand.MarketCouponInput> coupons,
            final List<ProductApplicationService.CreateCommand.MarketPaymentPromotionInput> promotions) {
        return ProductApplicationService.CreateCommand.builder()
                .marketCode("MUSINSA").marketProductCode("P-1").brandCode(BrandCode.NIKE)
                .inStock(true).observedAt(NOW).validUntil(NOW.plusSeconds(60))
                .options(List.of()).marketProduct(musinsa(coupons, promotions)).build();
    }

    private static ProductApplicationService.CreateCommand.MusinsaMarketProductInput musinsa(
            final List<ProductApplicationService.CreateCommand.MarketCouponInput> coupons,
            final List<ProductApplicationService.CreateCommand.MarketPaymentPromotionInput> promotions) {
        return ProductApplicationService.CreateCommand.MusinsaMarketProductInput.builder()
                .isLimitedDc(false).isOutlet(false).isDrop(false)
                .additionalEarningAmount(money("0"))
                .extraDiscountAmount(money("0"))
                .coupons(coupons).paymentPromotions(promotions).build();
    }

    private static ProductApplicationService.CreateCommand.MarketCouponInput coupon(
            final String id) {
        return couponInput(id, new BigDecimal("6"), null, money("12000"), null, null, null);
    }

    private static ProductApplicationService.CreateCommand.MarketCouponInput couponInput(
            final String code,
            final BigDecimal discountRate,
            final Money discountAmount,
            final Money maxDiscountAmount,
            final Money minPurchaseAmount,
            final Instant startDate,
            final Instant endDate) {
        return ProductApplicationService.CreateCommand.MarketCouponInput.builder()
                .couponCode(code)
                .discountRate(discountRate)
                .discountAmount(discountAmount)
                .maxDiscountAmount(maxDiscountAmount)
                .minPurchaseAmount(minPurchaseAmount)
                .startDate(startDate)
                .endDate(endDate)
                .build();
    }

    private static ProductApplicationService.CreateCommand.MarketPaymentPromotionInput promotion(
            final String id, final Instant start, final Instant end) {
        return ProductApplicationService.CreateCommand.MarketPaymentPromotionInput.builder()
                .promotionCode(id).paymentMethod(paymentMethod("CARD"))
                .discountAmount(money("0")).minAmount(null).isApplicable(true)
                .startDate(start).endDate(end).build();
    }

    private static ProductApplicationService.PaymentMethod paymentMethod(final String category) {
        return ProductApplicationService.PaymentMethod.builder()
                .categoryName(category).providerName(null).build();
    }

    private static Money money(final String amount) {
        return new Money(new BigDecimal(amount));
    }

    private static final Instant NOW = Instant.parse("2026-08-31T08:00:00Z");
}
