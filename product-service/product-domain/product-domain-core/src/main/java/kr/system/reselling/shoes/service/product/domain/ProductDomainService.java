package kr.system.reselling.shoes.service.product.domain;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.Condition;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.IntegrationApproval;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.event.IntegrationApprovalEvent;
import kr.system.reselling.shoes.service.product.domain.event.ObservationCreatedEvent;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.valueobject.IncomingIntegration;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProductOption;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

@org.jspecify.annotations.NullMarked
public interface ProductDomainService {

    ObservationCreatedEvent acceptCollection(
            @NonNull Product product,
            @NonNull Observation observation,
            @Nullable Observation currentObservation,
            @NonNull BrandCode brandCode,
            @NonNull List<ProductOption> pricedOptions,
            @NonNull List<Promotion> definitions,
            @NonNull List<CouponGroup> groups);

    IntegrationApprovalEvent acceptIntegration(
            @NonNull Product product,
            @NonNull Observation observation,
            @NonNull IncomingIntegration incomingIntegration,
            @NonNull List<String> failureMessages);

    IntegrationApprovalEvent cancelIntegration(
            @NonNull IntegrationApproval approval,
            @NonNull List<String> failureMessages);

    ProfitCalculationEvent calculateProfit(
            @NonNull Product buyingProduct,
            @NonNull Product sellingProduct,
            @NonNull ArticleVariant articleVariant,
            @NonNull Condition condition,
            @NonNull List<Promotion> definitions,
            @NonNull List<Promotion> buyingPolicies,
            @NonNull List<CouponGroup> couponGroups,
            @NonNull Instant evaluatedAt);

    List<Integer> registeredGrades(@NonNull Collection<Promotion> policies);

    List<PromotionId> eligibleCollectionPromotionIds(
            @NonNull String marketCode,
            @NonNull List<Promotion> policies,
            @Nullable Boolean gradeDiscountEligible,
            boolean limitedDc,
            boolean outlet,
            boolean drop);
}
