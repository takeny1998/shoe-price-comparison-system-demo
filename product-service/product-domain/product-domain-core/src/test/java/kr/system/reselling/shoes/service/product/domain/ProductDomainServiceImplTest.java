package kr.system.reselling.shoes.service.product.domain;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Condition;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.ObservationOption;
import kr.system.reselling.shoes.service.product.domain.entity.Resolution;
import kr.system.reselling.shoes.service.product.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.CouponPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.PaymentPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupId;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupPolicy;
import kr.system.reselling.shoes.service.product.domain.valueobject.DiscountBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.EarningBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.FixedAmount;
import kr.system.reselling.shoes.service.product.domain.valueobject.GradeCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.MinimumAmountCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.PaymentCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.PercentageAmount;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProductOption;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import kr.system.reselling.shoes.service.product.domain.valueobject.TimeCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.TimeRange;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductDomainServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-10-11T03:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final ArticleVariant VARIANT = new ArticleVariant(
            UUID.fromString("00000000-0000-0000-0000-000000000001"),
            UUID.fromString("00000000-0000-0000-0000-000000000002"));
    private static final PaymentMethod MUSINSA_MONEY = new PaymentMethod("무신사머니", null);
    private static final PaymentMethod CARD = new PaymentMethod("카드", null);

    private final ProductDomainServiceImpl service = new ProductDomainServiceImpl(CLOCK);

    @Test
    void acceptsPricedOptionsByObservationIdentityAndRetainsUnavailableHistory() {
        final Product product = product("POIZON", TradeType.SELLING, "120000", List.of());
        final Resolution article = Resolution.builder()
                .id(new ResolutionId(UUID.randomUUID()))
                .resolutionText(new BindingText("ARTICLE"))
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, new CatalogEntryId(VARIANT.articleId())))
                .build();
        final Resolution size = Resolution.builder()
                .id(new ResolutionId(UUID.randomUUID()))
                .resolutionText(new BindingText("270"))
                .variant(new ResolutionVariant.Size(List.of(new CatalogEntryId(VARIANT.sizeId()))))
                .build();
        final ObservationOption available = ObservationOption.builder().inStock(true).build();
        final ObservationOption unavailable = ObservationOption.builder().inStock(false).build();
        final ObservationOption noPrice = ObservationOption.builder().inStock(false).build();
        final List<ObservationOption> options = List.of(available, unavailable, noPrice);
        options.forEach(option -> option.initialize(article, size));
        final Observation observation = Observation.builder()
                .productId(product.getId()).observedAt(NOW).validUntil(NOW.plusSeconds(3600))
                .options(options).build();
        final ProductOption current = new ProductOption(available.getId(), available.getArticleVariants(),
                money("150000"), List.of());
        final ProductOption historical = new ProductOption(unavailable.getId(), unavailable.getArticleVariants(),
                money("130000"), List.of());
        final List<ProductOption> previous = product.getOptions();
        final ObservationId previousObservationId = product.getCurrentObservationId();
        final ProductOption invalid = new ProductOption(unavailable.getId(), unavailable.getArticleVariants(),
                money("130000"), List.of(PromotionId.policy("POIZON", "MISSING")));

        assertThatThrownBy(() -> service.acceptCollection(product, observation, null, BrandCode.NIKE,
                List.of(current, invalid), List.of(), List.of()))
                .isInstanceOf(ProductDomainException.class);
        assertThat(observation.getId()).isNull();
        assertThat(available.getCalculatedPrice()).isNull();
        assertThat(unavailable.getCalculatedPrice()).isNull();
        assertThat(product.getCurrentObservationId()).isEqualTo(previousObservationId);
        assertThat(product.getOptions()).isEqualTo(previous);

        final kr.system.reselling.shoes.service.product.domain.event.ObservationCreatedEvent event =
                service.acceptCollection(product, observation, null, BrandCode.NIKE,
                        List.of(historical, current), List.of(), List.of());
        assertThat(event.getObservation()).isSameAs(observation);
        assertThat(observation.getId()).isNotNull();
        assertThat(observation.getOptions()).containsExactly(available, unavailable, noPrice);
        assertThat(available.getCalculatedPrice().getAmount()).isEqualByComparingTo("150000");
        assertThat(unavailable.getCalculatedPrice().getAmount()).isEqualByComparingTo("130000");
        assertThat(noPrice.getCalculatedPrice()).isNull();
        assertThat(available.getArticleResolutionId()).isEqualTo(article.getId());
        assertThat(available.getSizeResolutionId()).isEqualTo(size.getId());
        assertThat(available.getArticleVariants()).containsExactly(VARIANT);
        assertThat(product.getCurrentObservationId()).isEqualTo(observation.getId());
        assertThat(product.getOptions()).containsExactly(current);
    }

    @Test
    void selectsCollectionPoliciesByDomainEligibilityRules() {
        final Promotion coupon = CouponPromotion.builder()
                .id(PromotionId.coupon("MUSINSA", "SAVE"))
                .name("쿠폰")
                .build();
        final Promotion moneyEarning = PaymentPromotion.builder()
                .id(PromotionId.payment("MUSINSA", "M_MONEY"))
                .name("기존 합산 적립")
                .condition(new PaymentCondition(MUSINSA_MONEY))
                .benefit(new EarningBenefit(new FixedAmount(money("100"))))
                .build();
        final Promotion paymentEarning = PaymentPromotion.builder()
                .id(PromotionId.payment("MUSINSA", "CARD_EARNING"))
                .name("결제 적립")
                .condition(new GradeCondition(1))
                .condition(new PaymentCondition(CARD))
                .benefit(new EarningBenefit(new FixedAmount(money("100"))))
                .build();
        final Promotion gradeDiscount = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "GRADE_DISCOUNT"))
                .name("등급 할인")
                .condition(new GradeCondition(1))
                .benefit(new DiscountBenefit(new FixedAmount(money("100"))))
                .build();
        final Promotion purchaseEarning = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "GRADE_PURCHASE_EARNING"))
                .name("일반 구매 적립")
                .condition(new GradeCondition(1))
                .benefit(new EarningBenefit(new FixedAmount(money("100"))))
                .build();
        final Promotion ungradedDiscount = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "UNRANKED_DISCOUNT"))
                .name("일반 할인")
                .benefit(new DiscountBenefit(new FixedAmount(money("100"))))
                .build();
        final List<Promotion> policies = List.of(
                coupon, moneyEarning, paymentEarning, gradeDiscount, purchaseEarning, ungradedDiscount);

        assertThat(service.eligibleCollectionPromotionIds(
                "MUSINSA", policies, false, true, true, true))
                .containsExactly(moneyEarning.getId(), paymentEarning.getId(), ungradedDiscount.getId());
        assertThat(service.eligibleCollectionPromotionIds(
                "MUSINSA", policies, true, true, false, false))
                .containsExactly(moneyEarning.getId(), paymentEarning.getId(), gradeDiscount.getId(),
                        purchaseEarning.getId(), ungradedDiscount.getId());
    }

    @Test
    void collectionPolicyEligibilityUsesLimitedDcFallbackOnlyForMusinsa() {
        final Promotion gradeDiscount = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "GRADE_DISCOUNT"))
                .name("등급 할인")
                .condition(new GradeCondition(1))
                .benefit(new DiscountBenefit(new FixedAmount(money("100"))))
                .build();
        final Promotion gradeEarning = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "GRADE_EARNING"))
                .name("등급 적립")
                .condition(new GradeCondition(1))
                .benefit(new EarningBenefit(new FixedAmount(money("100"))))
                .build();
        final List<Promotion> policies = List.of(gradeDiscount, gradeEarning);

        assertThat(service.eligibleCollectionPromotionIds(
                "MUSINSA", policies, null, true, false, false))
                .containsExactly(gradeEarning.getId());
        assertThat(service.eligibleCollectionPromotionIds(
                "POIZON", policies, true, false, false, false))
                .isEmpty();
    }

    @Test
    void appliesOneCombinedMusinsaMoneyRateWithTenWonRounding() {
        final Promotion registeredGrade = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "GRADE_1"))
                .name("등급 확인용")
                .condition(new GradeCondition(1))
                .benefit(new DiscountBenefit(new FixedAmount(Money.ZERO)))
                .build();
        final PaymentPromotion money = paymentEarning("M_MONEY", "1.5");
        final List<Promotion> definitions = List.of(registeredGrade, money);

        final ProfitCalculationEvent event = service.calculateProfit(
                product("MUSINSA", TradeType.BUYING, "110990",
                        List.of(registeredGrade.getId(), money.getId())),
                product("POIZON", TradeType.SELLING, "150000", List.of()),
                VARIANT,
                new Condition("MUSINSA", 1, List.of(MUSINSA_MONEY), true),
                definitions,
                List.of(registeredGrade),
                List.of(),
                NOW);

        assertThat(event.getStatus()).isEqualTo(ProfitCalculationStatus.COMPLETED);
        assertThat(event.getBuyingPriceResult().price().getAmount()).isEqualByComparingTo("109330.00");
        assertThat(event.getBuyingPriceResult().appliedPromotions())
                .containsEntry(money, new Money(new BigDecimal("1660.00")));
    }

    @Test
    void minimumPaymentAmountUsesPriceAfterEarlierDiscounts() {
        final Promotion registeredGrade = registeredGrade();
        final Promotion productDiscount = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "PRODUCT_DISCOUNT"))
                .name("상품 할인")
                .benefit(new DiscountBenefit(new FixedAmount(money("32000"))))
                .build();
        final PaymentPromotion paymentDiscount = PaymentPromotion.builder()
                .id(PromotionId.payment("MUSINSA", "MINIMUM_70000"))
                .name("7만 원 이상 결제 할인")
                .condition(new PaymentCondition(CARD))
                .condition(new MinimumAmountCondition(money("70000")))
                .benefit(new DiscountBenefit(new FixedAmount(money("1000"))))
                .build();
        final List<Promotion> definitions = List.of(registeredGrade, productDiscount, paymentDiscount);

        final ProfitCalculationEvent event = service.calculateProfit(
                product("MUSINSA", TradeType.BUYING, "100000", List.of(
                        registeredGrade.getId(), productDiscount.getId(), paymentDiscount.getId())),
                product("POIZON", TradeType.SELLING, "120000", List.of()),
                VARIANT,
                new Condition("MUSINSA", 1, List.of(CARD), true),
                definitions,
                List.of(registeredGrade),
                List.of(),
                NOW);

        assertThat(event.getBuyingPriceResult().price().getAmount()).isEqualByComparingTo("68000.00");
        assertThat(event.getBuyingPriceResult().appliedPromotions())
                .containsEntry(productDiscount, money("32000"))
                .doesNotContainKey(paymentDiscount);
    }

    @Test
    void couponGroupCanRestoreAndExcludeObservedCouponsWithoutChangingOptionReferences() {
        final Promotion firstCoupon = coupon("FIRST", "5000");
        final Promotion replacementCoupon = coupon("REPLACEMENT", "8000");
        final List<Promotion> definitions = List.of(firstCoupon, replacementCoupon);
        final Product buying = product("MUSINSA", TradeType.BUYING, "100000",
                List.of(firstCoupon.getId()));
        final CouponGroup replace = CouponGroup.builder()
                .id(new CouponGroupId(UUID.fromString("00000000-0000-0000-0000-000000000003")))
                .name("우선 쿠폰")
                .priority(1)
                .createdAt(NOW.minusSeconds(10))
                .policy(CouponGroupPolicy.REPLACE)
                .couponId(firstCoupon.getId())
                .couponId(replacementCoupon.getId())
                .build();
        final CouponGroup exclude = CouponGroup.builder()
                .id(new CouponGroupId(UUID.fromString("00000000-0000-0000-0000-000000000004")))
                .name("제외")
                .priority(2)
                .createdAt(NOW)
                .policy(CouponGroupPolicy.EXCLUDE)
                .couponId(replacementCoupon.getId())
                .build();
        final CouponGroup samePriorityReplace = CouponGroup.builder()
                .id(new CouponGroupId(UUID.randomUUID()))
                .name("같은 우선순위의 먼저 등록된 대체 그룹")
                .priority(5)
                .createdAt(NOW.minusSeconds(20))
                .policy(CouponGroupPolicy.REPLACE)
                .couponId(firstCoupon.getId())
                .couponId(replacementCoupon.getId())
                .build();
        final CouponGroup samePriorityExclude = CouponGroup.builder()
                .id(new CouponGroupId(UUID.randomUUID()))
                .name("같은 우선순위의 나중 등록된 제외 그룹")
                .priority(5)
                .createdAt(NOW.minusSeconds(10))
                .policy(CouponGroupPolicy.EXCLUDE)
                .couponId(replacementCoupon.getId())
                .build();

        final ProfitCalculationEvent replaced = service.calculateProfit(
                buying,
                product("POIZON", TradeType.SELLING, "120000", List.of()),
                VARIANT,
                new Condition("MUSINSA", 1, List.of(CARD), true),
                definitions,
                List.of(registeredGrade()),
                List.of(replace),
                NOW);
        final ProfitCalculationEvent excluded = service.calculateProfit(
                buying,
                product("POIZON", TradeType.SELLING, "120000", List.of()),
                VARIANT,
                new Condition("MUSINSA", 1, List.of(CARD), true),
                definitions,
                List.of(registeredGrade()),
                List.of(exclude, replace),
                NOW);
        final ProfitCalculationEvent samePriorityExcluded = service.calculateProfit(
                buying,
                product("POIZON", TradeType.SELLING, "120000", List.of()),
                VARIANT,
                new Condition("MUSINSA", 1, List.of(CARD), true),
                definitions,
                List.of(registeredGrade()),
                List.of(samePriorityExclude, samePriorityReplace),
                NOW);

        assertThat(replaced.getBuyingPriceResult().price().getAmount()).isEqualByComparingTo("92000.00");
        assertThat(replaced.getBuyingPriceResult().appliedPromotions()).containsKey(replacementCoupon);
        assertThat(excluded.getBuyingPriceResult().price().getAmount()).isEqualByComparingTo("95000.00");
        assertThat(excluded.getBuyingPriceResult().appliedPromotions()).containsKey(firstCoupon);
        assertThat(excluded.getBuyingProduct().getOptions().get(0).promotionIds())
                .containsExactly(firstCoupon.getId());
        assertThat(samePriorityExcluded.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("95000.00");
        assertThat(samePriorityExcluded.getBuyingPriceResult().appliedPromotions())
                .containsKey(firstCoupon)
                .doesNotContainKey(replacementCoupon);
        assertThat(replace.getPolicy()).isEqualTo(CouponGroupPolicy.REPLACE);
    }

    @Test
    void updatedReferencedDefinitionAppliesButNewUnreferencedPolicyDoesNotChangeCurrentProduct() {
        final Promotion grade = registeredGrade();
        final PromotionId existingId = PromotionId.policy("MUSINSA", "EXISTING_DISCOUNT");
        final Promotion oldDefinition = Promotion.builder()
                .id(existingId)
                .name("이전 정의")
                .condition(new GradeCondition(1))
                .benefit(new DiscountBenefit(new FixedAmount(money("1000"))))
                .build();
        final Promotion updatedDefinition = Promotion.builder()
                .id(existingId)
                .name("수정된 정의")
                .condition(new GradeCondition(1))
                .benefit(new DiscountBenefit(new FixedAmount(money("5000"))))
                .build();
        final Promotion newUnreferencedPolicy = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "NEW_UNREFERENCED"))
                .name("신규 미참조 정책")
                .benefit(new DiscountBenefit(new FixedAmount(money("10000"))))
                .build();
        final Product buying = product("MUSINSA", TradeType.BUYING, "100000",
                List.of(grade.getId(), existingId));
        final Product selling = product("POIZON", TradeType.SELLING, "120000", List.of());
        final Condition condition = new Condition("MUSINSA", 1, List.of(), false);

        final ProfitCalculationEvent beforeUpdate = service.calculateProfit(
                buying,
                selling,
                VARIANT,
                condition,
                List.of(grade, oldDefinition),
                List.of(grade, oldDefinition),
                List.of(),
                NOW);
        final ProfitCalculationEvent afterUpdate = service.calculateProfit(
                buying,
                selling,
                VARIANT,
                condition,
                List.of(grade, updatedDefinition),
                List.of(grade, updatedDefinition),
                List.of(),
                NOW);
        final ProfitCalculationEvent withNewUnreferencedPolicy = service.calculateProfit(
                buying,
                selling,
                VARIANT,
                condition,
                List.of(grade, updatedDefinition, newUnreferencedPolicy),
                List.of(grade, updatedDefinition, newUnreferencedPolicy),
                List.of(),
                NOW);

        assertThat(beforeUpdate.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("99000.00");
        assertThat(afterUpdate.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("95000.00");
        assertThat(withNewUnreferencedPolicy.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("95000.00");
        assertThat(withNewUnreferencedPolicy.getBuyingPriceResult().appliedPromotions())
                .containsKey(updatedDefinition)
                .doesNotContainKey(newUnreferencedPolicy);
        assertThat(buying.getOptions().getFirst().promotionIds())
                .contains(existingId)
                .doesNotContain(newUnreferencedPolicy.getId());
    }

    @Test
    void sellingPriceTiesReturnEveryMatchingOptionId() {
        final ObservationOptionId first = optionId(10);
        final ObservationOptionId second = optionId(11);
        final Product buying = Product.builder()
                .id(new ProductId(UUID.randomUUID()))
                .marketId(new ProductMarketId("MUSINSA", "BUY"))
                .tradeType(TradeType.BUYING)
                .options(List.of(option(optionId(12), "100000", List.of())))
                .build();
        final Product selling = Product.builder()
                .id(new ProductId(UUID.randomUUID()))
                .marketId(new ProductMarketId("POIZON", "SELL"))
                .tradeType(TradeType.SELLING)
                .options(List.of(option(first, "150000", List.of()), option(second, "150000", List.of())))
                .build();
        final Promotion grade = registeredGrade();
        final ProfitCalculationEvent event = service.calculateProfit(
                buying, selling, VARIANT,
                new Condition("MUSINSA", 1, List.of(CARD), true),
                List.of(grade), List.of(grade), List.of(), NOW);

        assertThat(event.getSellingOptionIds()).containsExactly(first, second);
    }

    @Test
    void moneyEarningIsNotAppliedWhenMoneyIsNotAnAvailablePaymentMethod() {
        final Promotion money = paymentEarning("M_MONEY", "1.5");

        final ProfitCalculationEvent event = calculateBuying(
                "110990",
                List.of(money),
                new Condition("MUSINSA", 1, List.of(CARD), true),
                NOW,
                List.of(registeredGrade()));

        assertThat(event.getStatus()).isEqualTo(ProfitCalculationStatus.COMPLETED);
        assertThat(event.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("110990.00");
        assertThat(event.getBuyingPriceResult().appliedPromotions()).isEmpty();
    }

    @Test
    void excludesEarningWhenMemberConditionDisablesEarningBenefits() {
        final Promotion discount = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "FIXED_DISCOUNT"))
                .name("정액 할인")
                .benefit(new DiscountBenefit(new FixedAmount(money("5000"))))
                .build();
        final Promotion earning = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "FIXED_EARNING"))
                .name("일반 적립")
                .benefit(new EarningBenefit(new FixedAmount(money("2000"))))
                .build();

        final ProfitCalculationEvent event = calculateBuying(
                "100000",
                List.of(discount, earning),
                new Condition("MUSINSA", 1, List.of(), false),
                NOW,
                List.of(registeredGrade()));

        assertThat(event.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("95000.00");
        assertThat(event.getBuyingPriceResult().appliedPromotions())
                .containsEntry(discount, money("5000"))
                .doesNotContainKey(earning);
    }

    @Test
    void choosesCouponByFinalEconomicPriceAcrossPaymentMinimum() {
        final Promotion grade = registeredGrade();
        final Promotion firstCoupon = coupon("A", "20000");
        final Promotion secondCoupon = coupon("B", "10000");
        final PaymentPromotion paymentDiscount = PaymentPromotion.builder()
                .id(PromotionId.payment("MUSINSA", "CARD_MINIMUM"))
                .name("최소 결제 할인")
                .condition(new PaymentCondition(CARD))
                .condition(new MinimumAmountCondition(money("90000")))
                .benefit(new DiscountBenefit(new FixedAmount(money("15000"))))
                .build();

        final ProfitCalculationEvent event = calculateBuying(
                "100000",
                List.of(grade, firstCoupon, secondCoupon, paymentDiscount),
                new Condition("MUSINSA", 1, List.of(CARD), true),
                NOW,
                List.of(grade));

        assertThat(event.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("75000.00");
        assertThat(event.getBuyingPriceResult().appliedPromotions())
                .containsEntry(secondCoupon, money("10000"))
                .containsEntry(paymentDiscount, money("15000"))
                .doesNotContainKey(firstCoupon);
    }

    @Test
    void capsDiscountAtCurrentPrice() {
        final Promotion excessiveDiscount = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "EXCESSIVE_DISCOUNT"))
                .name("초과 할인")
                .benefit(new DiscountBenefit(new FixedAmount(money("15000"))))
                .build();

        final ProfitCalculationEvent event = calculateBuying(
                "10000", List.of(excessiveDiscount),
                new Condition("MUSINSA", 1, List.of(), true), NOW);

        assertThat(event.getBuyingPriceResult().price().getAmount()).isEqualByComparingTo("0.00");
        assertThat(event.getBuyingPriceResult().appliedPromotions())
                .containsEntry(excessiveDiscount, money("10000"));
    }

    @Test
    void capsEarningAtRemainingPrice() {
        final Promotion excessiveEarning = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "EXCESSIVE_EARNING"))
                .name("초과 적립")
                .benefit(new EarningBenefit(new FixedAmount(money("15000"))))
                .build();

        final ProfitCalculationEvent event = calculateBuying(
                "10000", List.of(excessiveEarning),
                new Condition("MUSINSA", 1, List.of(), true), NOW);

        assertThat(event.getBuyingPriceResult().price().getAmount()).isEqualByComparingTo("0.00");
        assertThat(event.getBuyingPriceResult().appliedPromotions()
                .get(excessiveEarning).getAmount()).isEqualByComparingTo("10000");
    }

    @Test
    void percentageDiscountFloorsByRoundingUnitAndHonorsMaximum() {
        final Promotion rounded = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "ROUNDED"))
                .name("정률 할인")
                .benefit(new DiscountBenefit(new PercentageAmount(
                        new BigDecimal("7"), null, money("10"))))
                .build();
        final Promotion capped = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "CAPPED"))
                .name("상한 정률 할인")
                .benefit(new DiscountBenefit(new PercentageAmount(
                        new BigDecimal("7"), money("3000"), money("10"))))
                .build();

        final ProfitCalculationEvent roundedEvent = calculateBuying(
                "99990", List.of(rounded),
                new Condition("MUSINSA", 1, List.of(), true), NOW);
        final ProfitCalculationEvent cappedEvent = calculateBuying(
                "99990", List.of(capped),
                new Condition("MUSINSA", 1, List.of(), true), NOW);

        assertThat(roundedEvent.getBuyingPriceResult().appliedPromotions()
                .get(rounded).getAmount()).isEqualByComparingTo("6990");
        assertThat(cappedEvent.getBuyingPriceResult().appliedPromotions()
                .get(capped).getAmount()).isEqualByComparingTo("3000");
    }

    @Test
    void timeConditionIncludesBothEndpointsAndExcludesAfterEnd() {
        final Instant end = NOW.plusSeconds(60);
        final Promotion promotion = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "TIME_BOUND"))
                .name("기간 경계 할인")
                .condition(new TimeCondition(new TimeRange(NOW, end)))
                .benefit(new DiscountBenefit(new FixedAmount(money("1000"))))
                .build();

        final ProfitCalculationEvent atStart = calculateBuying(
                "100000", List.of(promotion),
                new Condition("MUSINSA", 1, List.of(), true), NOW);
        final ProfitCalculationEvent atEnd = calculateBuying(
                "100000", List.of(promotion),
                new Condition("MUSINSA", 1, List.of(), true), end);
        final ProfitCalculationEvent afterEnd = calculateBuying(
                "100000", List.of(promotion),
                new Condition("MUSINSA", 1, List.of(), true), end.plusNanos(1));

        assertThat(atStart.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("99000.00");
        assertThat(atEnd.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("99000.00");
        assertThat(afterEnd.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("100000.00");
    }

    @Test
    void paymentBenefitRequiresCompatibleProvider() {
        final PaymentPromotion cardDiscount = PaymentPromotion.builder()
                .id(PromotionId.payment("MUSINSA", "SAMSUNG_CARD"))
                .name("삼성카드 할인")
                .condition(new PaymentCondition(new PaymentMethod("카드", "무신사 삼성카드")))
                .benefit(new DiscountBenefit(new FixedAmount(money("5000"))))
                .build();

        final ProfitCalculationEvent incompatible = calculateBuying(
                "100000", List.of(cardDiscount),
                new Condition("MUSINSA", 1, List.of(new PaymentMethod("카드", "다른 카드")), true),
                NOW);
        final ProfitCalculationEvent compatible = calculateBuying(
                "100000", List.of(cardDiscount),
                new Condition("MUSINSA", 1, List.of(new PaymentMethod("카드", "무신사 삼성카드")), true),
                NOW);

        assertThat(incompatible.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("100000.00");
        assertThat(compatible.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("95000.00");
    }

    @Test
    void acceptsRegisteredZeroPercentGradeAndRejectsUnregisteredGrade() {
        final Promotion zeroGrade = Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "ZERO_GRADE"))
                .name("유효 0% 등급")
                .condition(new GradeCondition(1))
                .benefit(new DiscountBenefit(new PercentageAmount(
                        BigDecimal.ZERO, null, money("10"))))
                .build();

        final ProfitCalculationEvent registered = calculateBuying(
                "100000", List.of(zeroGrade),
                new Condition("MUSINSA", 1, List.of(), true), NOW,
                List.of(zeroGrade));
        final ProfitCalculationEvent unregistered = calculateBuying(
                "100000", List.of(),
                new Condition("MUSINSA", 2, List.of(), true), NOW,
                List.of(zeroGrade));

        assertThat(registered.getStatus()).isEqualTo(ProfitCalculationStatus.COMPLETED);
        assertThat(registered.getBuyingPriceResult().price().getAmount())
                .isEqualByComparingTo("100000.00");
        assertThat(unregistered.getStatus()).isEqualTo(ProfitCalculationStatus.FAILED);
    }

    @Test
    void poizonWithoutBenefitsKeepsSourceSellingPrice() {
        final ProfitCalculationEvent event = calculateBuying(
                "100000", List.of(),
                new Condition("MUSINSA", 1, List.of(), true), NOW);

        assertThat(event.getSellingPrice().getAmount()).isEqualByComparingTo("120000.00");
    }

    private static Product product(
            final String marketCode,
            final TradeType tradeType,
            final String basePrice,
            final List<PromotionId> promotions) {
        return Product.builder()
                .id(new ProductId(UUID.randomUUID()))
                .marketId(new ProductMarketId(marketCode, marketCode + "-PRODUCT"))
                .tradeType(tradeType)
                .options(List.of(option(new ObservationOptionId(UUID.randomUUID()), basePrice, promotions)))
                .build();
    }

    private static ProductOption option(
            final ObservationOptionId id,
            final String basePrice,
            final List<PromotionId> promotions) {
        return new ProductOption(id, Set.of(VARIANT), money(basePrice), promotions);
    }

    private static Promotion registeredGrade() {
        return Promotion.builder()
                .id(PromotionId.policy("MUSINSA", "GRADE_1"))
                .name("등급 확인용")
                .condition(new GradeCondition(1))
                .benefit(new DiscountBenefit(new FixedAmount(Money.ZERO)))
                .build();
    }

    private static PaymentPromotion paymentEarning(final String code, final String rate) {
        return PaymentPromotion.builder()
                .id(PromotionId.payment("MUSINSA", code))
                .name(code)
                .condition(new PaymentCondition(MUSINSA_MONEY))
                .benefit(new EarningBenefit(new PercentageAmount(
                        new BigDecimal(rate), null, money("10"))))
                .build();
    }

    private static CouponPromotion coupon(final String code, final String amount) {
        return CouponPromotion.builder()
                .id(PromotionId.coupon("MUSINSA", code))
                .name(code)
                .benefit(new DiscountBenefit(new FixedAmount(money(amount))))
                .build();
    }

    private static ObservationOptionId optionId(final long suffix) {
        return new ObservationOptionId(UUID.fromString("00000000-0000-0000-0000-%012d".formatted(suffix)));
    }

    private static Money money(final String amount) {
        return new Money(new BigDecimal(amount));
    }

    private ProfitCalculationEvent calculateBuying(
            final String basePrice,
            final List<Promotion> promotions,
            final Condition condition,
            final Instant evaluatedAt) {
        return calculateBuying(
                basePrice, promotions, condition, evaluatedAt, List.of(registeredGrade()));
    }

    private ProfitCalculationEvent calculateBuying(
            final String basePrice,
            final List<Promotion> promotions,
            final Condition condition,
            final Instant evaluatedAt,
            final List<Promotion> policies) {
        final List<Promotion> definitions = promotions;
        return service.calculateProfit(
                product("MUSINSA", TradeType.BUYING, basePrice,
                        promotions.stream().map(Promotion::getId).toList()),
                product("POIZON", TradeType.SELLING, "120000", List.of()),
                VARIANT,
                condition,
                definitions,
                policies,
                List.of(),
                evaluatedAt);
    }
}
