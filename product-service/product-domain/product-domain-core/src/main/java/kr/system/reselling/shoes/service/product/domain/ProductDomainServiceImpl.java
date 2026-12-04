package kr.system.reselling.shoes.service.product.domain;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.Condition;
import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.IntegrationApproval;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.ObservationOption;
import kr.system.reselling.shoes.service.product.domain.entity.PaymentPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.entity.CouponPromotion;
import kr.system.reselling.shoes.service.product.domain.event.IntegrationApprovalEvent;
import kr.system.reselling.shoes.service.product.domain.event.IntegrationAcceptedEvent;
import kr.system.reselling.shoes.service.product.domain.event.IntegrationCancelledEvent;
import kr.system.reselling.shoes.service.product.domain.event.IntegrationFailedEvent;
import kr.system.reselling.shoes.service.product.domain.event.ObservationCreatedEvent;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import kr.system.reselling.shoes.service.product.domain.pricing.MarketPriceResult;
import kr.system.reselling.shoes.service.product.domain.valueobject.Benefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupPolicy;
import kr.system.reselling.shoes.service.product.domain.valueobject.DiscountBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.EarningBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.GradeCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.IncomingIntegration;
import kr.system.reselling.shoes.service.product.domain.valueobject.PaymentCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProductOption;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Stream;
import java.util.Optional;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

@org.jspecify.annotations.NullMarked
public class ProductDomainServiceImpl implements ProductDomainService {

    private final Clock clock;

    public ProductDomainServiceImpl(final @NonNull Clock clock) {
        this.clock = clock;
    }

    @Override
    public ProfitCalculationEvent calculateProfit(
            final @NonNull Product buyingProduct,
            final @NonNull Product sellingProduct,
            final @NonNull ArticleVariant articleVariant,
            final @NonNull Condition condition,
            final @NonNull List<Promotion> definitions,
            final @NonNull List<Promotion> buyingPolicies,
            final @NonNull List<CouponGroup> couponGroups,
            final @NonNull Instant evaluatedAt) {
        final List<String> failures = new ArrayList<>();
        final List<ProductOption> buyingOptions = buyingProduct.getOptions().stream()
                .filter(option -> option.articleVariants().contains(articleVariant))
                .toList();
        final List<ProductOption> sellingOptions = sellingProduct.getOptions().stream()
                .filter(option -> option.articleVariants().contains(articleVariant))
                .toList();
        final boolean musinsa = "MUSINSA".equals(
                buyingProduct.getMarketId().marketCode());
        final List<Integer> registered = registeredGrades(buyingPolicies);
        final List<? extends @Nullable Integer> grades;
        if (!musinsa) {
            grades = Collections.singletonList(null);
        } else if (condition.isAll()) {
            grades = registered;
        } else if (Objects.equals(condition.gradeMarketCode(), "MUSINSA")
                && registered.contains(condition.gradeLevel())) {
            grades = List.of(condition.gradeLevel());
        } else {
            grades = List.of();
        }

        if (grades.isEmpty()) {
            failures.add("MUSINSA member grade is not available.");
        }
        if (buyingOptions.isEmpty()) {
            failures.add("Buying product option was not found.");
        }
        if (sellingOptions.isEmpty()) {
            failures.add("Selling product option was not found.");
        }
        if (!failures.isEmpty()) {
            return new ProfitCalculationEvent(
                    buyingProduct,
                    sellingProduct,
                    articleVariant,
                    null,
                    null,
                    List.of(),
                    evaluatedAt,
                    failures);
        }

        MarketPriceResult buyingResult = null;
        for (final ProductOption option : buyingOptions) {
            final MarketPriceResult candidate = calculateBestPrice(
                    option.basePrice(),
                    resolvePromotions(option.promotionIds(), definitions, couponGroups),
                    grades,
                    condition,
                    evaluatedAt);
            if (buyingResult == null || buyingResult.price().isGreaterThan(candidate.price())) {
                buyingResult = candidate;
            }
        }

        Money sellingPrice = null;
        final List<ObservationOptionId> sellingOptionIds = new ArrayList<>();
        for (final ProductOption option : sellingOptions) {
            final Money candidate = calculateBestPrice(
                    option.basePrice(),
                    resolvePromotions(option.promotionIds(), definitions, couponGroups),
                    Collections.singletonList(null),
                    condition,
                    evaluatedAt).price();
            if (sellingPrice == null || candidate.isGreaterThan(sellingPrice)) {
                sellingPrice = candidate;
                sellingOptionIds.clear();
                sellingOptionIds.add(option.observationOptionId());
            } else if (candidate.getAmount().compareTo(sellingPrice.getAmount()) == 0) {
                sellingOptionIds.add(option.observationOptionId());
            }
        }

        return new ProfitCalculationEvent(
                buyingProduct,
                sellingProduct,
                articleVariant,
                buyingResult,
                sellingPrice,
                sellingOptionIds,
                evaluatedAt,
                List.of());
    }

    @Override
    public ObservationCreatedEvent acceptCollection(
            final @NonNull Product product,
            final @NonNull Observation observation,
            final @Nullable Observation currentObservation,
            final @NonNull BrandCode brandCode,
            final @NonNull List<ProductOption> pricedOptions,
            final @NonNull List<Promotion> definitions,
            final @NonNull List<CouponGroup> groups) {
        if (!product.getId().equals(observation.getProductId())) {
            throw new ProductDomainException(
                    "Observation의 소속 Product가 다릅니다.");
        }
        if (currentObservation != null
                && !observation.getObservedAt().isAfter(currentObservation.getObservedAt())) {
            throw new ProductDomainException(
                    "현재 Observation보다 최신 Observation만 수용할 수 있습니다.");
        }

        final Instant createdAt = clock.instant();
        final Map<ObservationOption, @Nullable Money> prices = new LinkedHashMap<>();
        final List<ProductOption> currentOptions = new ArrayList<>();
        final List<? extends @Nullable Integer> grades = "MUSINSA".equals(product.getMarketId().marketCode())
                ? registeredGrades(definitions)
                : Collections.singletonList(null);
        for (final ObservationOption option : observation.getOptions()) {
            final Optional<ProductOption> priced = pricedOptions.stream()
                    .filter(candidate -> candidate.observationOptionId().equals(option.getId()))
                    .findFirst();
            if (priced.isEmpty()) {
                prices.put(option, null);
                continue;
            }
            final ProductOption candidate = priced.get();
            final MarketPriceResult result = calculateBestPrice(
                    candidate.basePrice(),
                    resolvePromotions(candidate.promotionIds(), definitions, groups),
                    grades,
                    Condition.ALL,
                    createdAt);
            prices.put(option, result == null ? null : result.price());
            if (Boolean.TRUE.equals(option.getInStock())) {
                currentOptions.add(candidate);
            }
        }
        observation.initialize(createdAt);
        prices.forEach(ObservationOption::calculatePrice);
        product.changeCurrentObservation(observation.getId(), brandCode, currentOptions);
        return ObservationCreatedEvent.builder()
                .observation(observation)
                .createdAt(createdAt)
                .build();
    }

    private List<Promotion> resolvePromotions(
            final @NonNull List<PromotionId> promotionIds,
            final @NonNull List<Promotion> definitions,
            final @NonNull List<CouponGroup> groups) {
        final List<PromotionId> observedCoupons = promotionIds.stream()
                .filter(id -> definitions.stream().anyMatch(promotion -> promotion.getId().equals(id)
                        && promotion instanceof CouponPromotion))
                .toList();
        final List<PromotionId> effectiveCoupons = applyCouponGroups(observedCoupons, groups);
        return Stream.concat(promotionIds.stream().filter(id -> !observedCoupons.contains(id)),
                        effectiveCoupons.stream())
                .distinct()
                .map(id -> definitions.stream().filter(promotion -> promotion.getId().equals(id))
                        .findFirst().orElseThrow(() -> new ProductDomainException(
                                "참조된 Promotion 정의를 모두 복원하지 못했습니다.")))
                .toList();
    }

    private List<PromotionId> applyCouponGroups(
            final @NonNull List<PromotionId> observedCouponIds,
            final @NonNull List<CouponGroup> groups) {
        final Set<PromotionId> effective = new LinkedHashSet<>(observedCouponIds);
        for (final CouponGroup group : groups.stream()
                .sorted(Comparator.comparingInt(CouponGroup::getPriority)
                        .thenComparing(CouponGroup::getCreatedAt))
                .toList()) {
            if (group.getPolicy() == CouponGroupPolicy.EXCLUDE) {
                effective.removeAll(group.getCouponIds());
                continue;
            }
            if (observedCouponIds.stream().anyMatch(group::replaces)) {
                effective.removeAll(group.getCouponIds());
                effective.addAll(group.getCouponIds());
            }
        }
        return List.copyOf(effective);
    }

    private int promotionOrder(final @NonNull Promotion promotion) {
        final boolean discount = promotion.getBenefit() instanceof DiscountBenefit;
        final boolean gradeSpecific = promotion.getConditions().stream()
                .anyMatch(GradeCondition.class::isInstance);
        if (promotion instanceof CouponPromotion) {
            return 0;
        }
        if (promotion instanceof PaymentPromotion) {
            if (discount) {
                return 3;
            }
            return gradeSpecific ? 6 : 7;
        }
        if (discount) {
            return gradeSpecific ? 2 : 1;
        }
        return gradeSpecific ? 4 : 5;
    }

    private MarketPriceResult calculatePrice(
            final @NonNull Money basePrice,
            final @NonNull List<Promotion> promotions,
            final @Nullable Integer grade,
            final @Nullable PaymentMethod paymentMethod,
            final boolean includeEarningBenefits,
            final @NonNull Instant evaluatedAt) {
        final List<Promotion> ordered = promotions.stream()
                .sorted(Comparator.comparingInt(this::promotionOrder))
                .toList();
        final Map<Promotion, Money> applied = new LinkedHashMap<>();
        Money price = basePrice;
        Money earnings = Money.ZERO;
        for (final Promotion promotion : ordered) {
            final Benefit benefit = promotion.getBenefit();
            if (!includeEarningBenefits && benefit instanceof EarningBenefit) {
                continue;
            }
            if (!promotion.matches(grade, paymentMethod, price, evaluatedAt)) {
                continue;
            }
            final Money amount = benefit.calculate(price);
            if (benefit instanceof DiscountBenefit) {
                final Money discount = Money.min(price, amount);
                if (Money.isPositive(discount)) {
                    price = price.subtract(discount);
                    applied.put(promotion, discount);
                }
                continue;
            }
            final Money earning = Money.min(price.subtract(earnings), amount);
            if (Money.isPositive(earning)) {
                earnings = earnings.add(earning);
                applied.put(promotion, earning);
            }
        }
        return new MarketPriceResult(
                basePrice,
                price.subtract(earnings),
                applied,
                paymentMethod);
    }

    private List<PaymentMethod> candidatePaymentMethods(
            final @NonNull List<Promotion> promotions,
            final @NonNull Condition condition) {
        final List<PaymentMethod> offered = promotions.stream()
                .flatMap(promotion -> promotion.getConditions().stream())
                .filter(PaymentCondition.class::isInstance)
                .map(PaymentCondition.class::cast)
                .map(PaymentCondition::paymentMethod)
                .distinct()
                .toList();
        if (condition.isAll()) {
            return offered;
        }
        return offered.stream()
                .flatMap(method -> condition.availablePaymentMethods().stream()
                        .flatMap(available -> method.intersection(available).stream()))
                .distinct()
                .toList();
    }

    private List<@Nullable Promotion> optionalCandidates(
            final @NonNull List<Promotion> promotions,
            final @NonNull Predicate<Promotion> predicate) {
        final List<@Nullable Promotion> candidates = new ArrayList<>();
        candidates.add(null);
        promotions.stream().filter(predicate).forEach(candidates::add);
        return candidates;
    }

    private @Nullable MarketPriceResult calculateBestPrice(
            final @NonNull Money basePrice,
            final @NonNull List<Promotion> promotions,
            final @NonNull List<? extends @Nullable Integer> grades,
            final @NonNull Condition condition,
            final @NonNull Instant evaluatedAt) {
        final List<Promotion> common = promotions.stream()
                .filter(promotion -> !(promotion instanceof CouponPromotion))
                .filter(promotion -> !(promotion instanceof PaymentPromotion)
                        || promotion.getBenefit() instanceof EarningBenefit)
                .toList();
        final List<@Nullable Promotion> coupons = optionalCandidates(
                promotions, CouponPromotion.class::isInstance);
        final List<@Nullable Promotion> paymentDiscounts = optionalCandidates(
                promotions,
                promotion -> promotion instanceof PaymentPromotion
                        && promotion.getBenefit() instanceof DiscountBenefit);
        final List<@Nullable PaymentMethod> paymentMethods = new ArrayList<>();
        paymentMethods.add(null);
        paymentMethods.addAll(candidatePaymentMethods(promotions, condition));
        MarketPriceResult best = null;
        for (final Integer grade : grades) {
            for (final PaymentMethod paymentMethod : paymentMethods) {
                final MarketPriceResult candidate = calculateBestCombination(
                        basePrice,
                        common,
                        coupons,
                        paymentDiscounts,
                        grade,
                        paymentMethod,
                        condition.includeEarningBenefits(),
                        evaluatedAt);
                if (best == null || best.price().isGreaterThan(candidate.price())) {
                    best = candidate;
                }
            }
        }
        return best;
    }

    private MarketPriceResult calculateBestCombination(
            final @NonNull Money basePrice,
            final @NonNull List<Promotion> common,
            final @NonNull List<@Nullable Promotion> coupons,
            final @NonNull List<@Nullable Promotion> paymentDiscounts,
            final @Nullable Integer grade,
            final @Nullable PaymentMethod paymentMethod,
            final boolean includeEarningBenefits,
            final @NonNull Instant evaluatedAt) {
        MarketPriceResult best = null;
        for (final Promotion coupon : coupons) {
            for (final Promotion paymentDiscount : paymentDiscounts) {
                final List<Promotion> candidate = new ArrayList<>(common);
                if (coupon != null) {
                    candidate.add(coupon);
                }
                if (paymentDiscount != null) {
                    candidate.add(paymentDiscount);
                }
                final MarketPriceResult result = calculatePrice(
                        basePrice,
                        candidate,
                        grade,
                        paymentMethod,
                        includeEarningBenefits,
                        evaluatedAt);
                if (best == null || best.price().isGreaterThan(result.price())) {
                    best = result;
                }
            }
        }
        return best;
    }

    @Override
    public List<Integer> registeredGrades(final @NonNull Collection<Promotion> policies) {
        return policies.stream()
                .filter(promotion -> !(promotion instanceof CouponPromotion))
                .filter(promotion -> !(promotion instanceof PaymentPromotion))
                .filter(promotion -> promotion.getBenefit() instanceof DiscountBenefit)
                .flatMap(promotion -> promotion.getConditions().stream())
                .filter(GradeCondition.class::isInstance)
                .map(GradeCondition.class::cast)
                .map(GradeCondition::gradeLevel)
                .distinct()
                .sorted()
                .toList();
    }

    @Override
    public List<PromotionId> eligibleCollectionPromotionIds(
            final @NonNull String marketCode,
            final @NonNull List<Promotion> policies,
            final @Nullable Boolean gradeDiscountEligible,
            final boolean limitedDc,
            final boolean outlet,
            final boolean drop) {
        if (!"MUSINSA".equals(marketCode)) {
            return List.of();
        }
        final boolean gradeDiscountAllowed = gradeDiscountEligible != null
                ? gradeDiscountEligible
                : !limitedDc;
        final List<PromotionId> ids = new ArrayList<>();
        for (final Promotion policy : policies) {
            if (policy instanceof CouponPromotion) {
                continue;
            }
            if (policy instanceof PaymentPromotion) {
                ids.add(policy.getId());
                continue;
            }
            final boolean gradeSpecific = policy.getConditions().stream()
                    .anyMatch(GradeCondition.class::isInstance);
            if (!gradeSpecific
                    || policy.getBenefit() instanceof DiscountBenefit && gradeDiscountAllowed
                    || !(policy.getBenefit() instanceof DiscountBenefit) && !outlet && !drop) {
                ids.add(policy.getId());
            }
        }
        return List.copyOf(ids);
    }

    @Override
    public IntegrationApprovalEvent acceptIntegration(
            final @NonNull Product product,
            final @NonNull Observation observation,
            final @NonNull IncomingIntegration incomingIntegration,
            final @NonNull List<String> failureMessages) {
        if (!product.isCurrent(observation.getId())) {
            failureMessages.add("현재 Observation이 아니므로 승인할 수 없습니다.");
        }
        if (observation.getRevision() != incomingIntegration.revision()) {
            failureMessages.add("현재 Observation Revision과 Integration Revision이 일치하지 않습니다.");
        }
        final Instant createdAt = clock.instant();
        final IntegrationApprovalStatus status = failureMessages.isEmpty()
                ? IntegrationApprovalStatus.APPROVED
                : IntegrationApprovalStatus.FAILED;
        final IntegrationApproval approval = IntegrationApproval.create(
                product, observation, incomingIntegration, status, createdAt);
        if (!failureMessages.isEmpty()) {
            return IntegrationFailedEvent.builder()
                    .integrationApproval(approval)
                    .failureMessages(failureMessages)
                    .createdAt(createdAt)
                    .build();
        }
        return IntegrationAcceptedEvent.builder()
                .integrationApproval(approval)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public IntegrationApprovalEvent cancelIntegration(
            final @NonNull IntegrationApproval approval,
            final @NonNull List<String> failureMessages) {
        final Instant createdAt = clock.instant();
        if (approval.getStatus() != IntegrationApprovalStatus.APPROVED) {
            failureMessages.add("APPROVED 상태의 ProductApproval만 취소할 수 있습니다. currentStatus=%s"
                    .formatted(approval.getStatus()));
        }
        if (!failureMessages.isEmpty()) {
            approval.updateStatus(IntegrationApprovalStatus.FAILED);
            return IntegrationFailedEvent.builder()
                    .integrationApproval(approval)
                    .failureMessages(failureMessages)
                    .createdAt(createdAt)
                    .build();
        }
        approval.updateStatus(IntegrationApprovalStatus.CANCELLED);
        return IntegrationCancelledEvent.builder()
                .integrationApproval(approval)
                .createdAt(createdAt)
                .build();
    }


}
