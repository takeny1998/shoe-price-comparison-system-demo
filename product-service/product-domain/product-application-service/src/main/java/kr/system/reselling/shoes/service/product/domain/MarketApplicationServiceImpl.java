package kr.system.reselling.shoes.service.product.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.CouponPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import kr.system.reselling.shoes.service.product.domain.exception.ProductNotFoundException;
import kr.system.reselling.shoes.service.product.domain.mapper.PromotionManagementMapper;
import kr.system.reselling.shoes.service.product.domain.ProductDomainService;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.CouponGroupInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.CouponGroupResult;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.PromotionInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.ManagedPromotionResult;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CouponGroupRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.PromotionRepository;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class MarketApplicationServiceImpl implements MarketApplicationService {

    private final PaymentMethodApplicationServiceImpl paymentMethods;
    private final ProductDomainService productDomainService;
    private final PromotionRepository promotionRepository;
    private final CouponGroupRepository couponGroupRepository;
    private final PromotionManagementMapper promotionMapper;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public @NonNull List<ManagedPromotionResult> findPromotions(final @NonNull String marketCode) {
        final List<Promotion> policies = promotionRepository.findPolicies(marketCode).stream()
                .filter(promotion -> !(promotion instanceof CouponPromotion))
                .toList();

        final List<PromotionId> registeredCoupons = couponGroupRepository.findAll().stream()
                .flatMap(group -> group.getCouponIds().stream())
                .filter(id -> marketCode.equals(id.marketCode()))
                .filter(id -> "COUPON".equals(id.source()))
                .distinct()
                .toList();
        return java.util.stream.Stream.concat(policies.stream(),
                        promotionRepository.findAllByIds(registeredCoupons).stream().filter(CouponPromotion.class::isInstance))
                .map(promotionMapper::toResult).toList();
    }

    @Override
    @Transactional
    public @NonNull ManagedPromotionResult createPromotion(final @NonNull PromotionInput input) {
        final Promotion promotion = promotionMapper.toDomain(input);
        if (promotionRepository.findById(promotion.getId()).isPresent()) {
            throw new ProductDomainException("Promotion already exists.");
        }
        return promotionMapper.toResult(promotionRepository.save(promotion));
    }

    @Override
    @Transactional
    public @NonNull ManagedPromotionResult updatePromotion(
            final @NonNull String promotionCode,
            final @NonNull PromotionInput input) {
        if (!promotionCode.equals(input.code())) {
            throw new ProductDomainException("Promotion code must match the path value.");
        }
        final Promotion promotion = promotionMapper.toDomain(input);
        promotionRepository.findById(promotion.getId())
                .orElseThrow(() -> new ProductNotFoundException("Promotion not found."));
        return promotionMapper.toResult(promotionRepository.save(promotion));
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull List<CouponGroupResult> findCouponGroups(final @NonNull String marketCode) {
        return couponGroupRepository.findAll().stream()
                .filter(group -> group.getCouponIds().stream()
                        .anyMatch(id -> marketCode.equals(id.marketCode())))
                .map(promotionMapper::toResult)
                .toList();
    }

    @Override
    @Transactional
    public @NonNull CouponGroupResult createCouponGroup(final @NonNull CouponGroupInput input) {
        final CouponGroup group = promotionMapper.newCouponGroup(input);
        group.initialize(clock.instant());
        return promotionMapper.toResult(couponGroupRepository.save(group));
    }

    @Override
    @Transactional
    public @NonNull CouponGroupResult updateCouponGroup(
            final @NonNull UUID couponGroupId,
            final @NonNull CouponGroupInput input) {
        final CouponGroup existing = couponGroupRepository.findById(
                        new CouponGroupId(couponGroupId))
                .orElseThrow(() -> new ProductNotFoundException("Coupon group not found."));
        if (existing.getCouponIds().stream()
                .anyMatch(id -> !input.marketCode().equals(id.marketCode()))) {
            throw new ProductDomainException("Coupon group market cannot be changed.");
        }
        return promotionMapper.toResult(couponGroupRepository.save(
                promotionMapper.updatedCouponGroup(existing, input)));
    }

    @Override
    @Transactional
    public void deleteCouponGroup(final @NonNull UUID couponGroupId) {
        final CouponGroupId id = new CouponGroupId(couponGroupId);
        if (couponGroupRepository.findById(id).isEmpty()) {
            throw new ProductNotFoundException("Coupon group not found.");
        }
        couponGroupRepository.delete(id);
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull List<Integer> findGrades(final @NonNull String marketCode) {
        return productDomainService.registeredGrades(promotionRepository.findPolicies(marketCode));
    }

    @Override
    public @NonNull List<PaymentMethodResult> findPaymentMethods(final @NonNull String marketCode) {
        return paymentMethods.findAll(marketCode);
    }
}
