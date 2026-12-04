package kr.system.reselling.shoes.service.product.domain;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import kr.system.reselling.shoes.service.product.domain.ProductDomainServiceImpl;
import kr.system.reselling.shoes.service.product.domain.mapper.PromotionManagementMapper;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.BenefitInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.BenefitKind;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.AmountKind;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.ConditionInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.ConditionKind;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.CouponGroupInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.PromotionInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.PromotionKind;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CouponGroupRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.PromotionRepository;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupId;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupPolicy;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MarketApplicationServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-10-14T03:00:00Z");

    private final PromotionRepository promotionRepository = mock(PromotionRepository.class);
    private final CouponGroupRepository couponGroupRepository = mock(CouponGroupRepository.class);
    private final PromotionManagementMapper promotionMapper = new PromotionManagementMapper();
    private final ProductDomainServiceImpl productDomainService =
            new ProductDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC));
    private final MarketApplicationServiceImpl service = new MarketApplicationServiceImpl(
            mock(PaymentMethodApplicationServiceImpl.class),
            productDomainService,
            promotionRepository,
            couponGroupRepository,
            promotionMapper,
            Clock.fixed(NOW, ZoneOffset.UTC));
    private final ValidatorFactory validatorFactory = Validation.buildDefaultValidatorFactory();
    private final Validator validator = validatorFactory.getValidator();

    @AfterEach
    void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void rejectsDuplicatePromotionRegistrationBeforeSaving() {
        final PromotionInput input = promotion("DUPLICATE", "Existing", PromotionKind.COUPON,
                fixedDiscount("1000"), List.of());
        final Promotion existing = promotionMapper.toDomain(input);
        when(promotionRepository.findById(existing.getId())).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.createPromotion(input))
                .isInstanceOf(ProductDomainException.class)
                .hasMessage("Promotion already exists.");

        verify(promotionRepository).findById(existing.getId());
        verify(promotionRepository, never()).save(any());
    }

    @Test
    void updatesTheExistingDefinitionUnderItsOriginalPromotionId() {
        final Promotion existing = promotionMapper.toDomain(promotion(
                "GRADE-ZERO", "기존 이름", PromotionKind.PROMOTION, fixedDiscount("1000"), List.of()));
        final PromotionInput updated = promotion(
                "GRADE-ZERO", "변경 이름", PromotionKind.PROMOTION, fixedDiscount("2000"), List.of());
        when(promotionRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(promotionRepository.save(any(Promotion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        final MarketApplicationService.ManagedPromotionResult result =
                service.updatePromotion("GRADE-ZERO", updated);

        assertThat(result.promotionCode()).isEqualTo("GRADE-ZERO");
        assertThat(result.name()).isEqualTo("변경 이름");
        verify(promotionRepository).save(any(Promotion.class));
    }

    @Test
    void rejectsAPathCodeThatDoesNotMatchThePromotionRequest() {
        assertThatThrownBy(() -> service.updatePromotion("PATH-CODE", promotion(
                "BODY-CODE", "이름", PromotionKind.PROMOTION, fixedDiscount("1000"), List.of())))
                .isInstanceOf(ProductDomainException.class)
                .hasMessage("Promotion code must match the path value.");

        verifyNoInteractions(promotionRepository);
    }

    @Test
    void exposesARegisteredZeroPercentGradePolicy() {
        final Promotion zeroPercentPolicy = promotionMapper.toDomain(promotion(
                "GRADE-ZERO", "0% 등급", PromotionKind.PROMOTION,
                new BenefitInput(BenefitKind.DISCOUNT, AmountKind.PERCENTAGE,
                        null, BigDecimal.ZERO, null, BigDecimal.ONE),
                List.of(new ConditionInput(ConditionKind.GRADE, 0, null, null, null, null, null))));
        when(promotionRepository.findPolicies("MUSINSA")).thenReturn(List.of(zeroPercentPolicy));

        assertThat(service.findGrades("MUSINSA")).containsExactly(0);
    }

    @Test
    void validatesThatCouponGroupCodesAreUniqueAtTheRequestBoundary() {
        final CouponGroupInput valid = group("기본 그룹", List.of("A", "B"));
        final CouponGroupInput duplicate = group("중복 그룹", List.of("A", "A"));

        assertThat(validator.validate(valid)).isEmpty();
        assertThat(validator.validate(duplicate))
                .extracting(violation -> violation.getMessage())
                .contains("Coupon codes must be unique");
    }

    @Test
    void preservesCouponGroupIdAndCreatedAtWhenUpdatingIt() {
        final UUID id = UUID.randomUUID();
        final Instant createdAt = NOW.minusSeconds(300);
        final CouponGroup existing = CouponGroup.builder()
                .id(new CouponGroupId(id))
                .createdAt(createdAt)
                .name("기존 그룹")
                .priority(1)
                .policy(CouponGroupPolicy.REPLACE)
                .couponId(PromotionId.coupon("MUSINSA", "A"))
                .build();
        when(couponGroupRepository.findById(new CouponGroupId(id))).thenReturn(Optional.of(existing));
        when(couponGroupRepository.save(any(CouponGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.updateCouponGroup(id, new CouponGroupInput(
                "MUSINSA", "변경 그룹", 2, CouponGroupPolicy.EXCLUDE, List.of("B")));

        final ArgumentCaptor<CouponGroup> saved = ArgumentCaptor.forClass(CouponGroup.class);
        verify(couponGroupRepository).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(new CouponGroupId(id));
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(createdAt);
        assertThat(saved.getValue().getCouponIds())
                .containsExactly(PromotionId.coupon("MUSINSA", "B"));
    }

    @Test
    void rejectsChangingCouponGroupMarketBeforeSaving() {
        final UUID id = UUID.randomUUID();
        final CouponGroup existing = CouponGroup.builder()
                .id(new CouponGroupId(id))
                .createdAt(NOW)
                .name("무신사 그룹")
                .priority(1)
                .policy(CouponGroupPolicy.REPLACE)
                .couponId(PromotionId.coupon("MUSINSA", "A"))
                .build();
        when(couponGroupRepository.findById(new CouponGroupId(id))).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.updateCouponGroup(id, new CouponGroupInput(
                "OTHER", "다른 시장", 1, CouponGroupPolicy.REPLACE, List.of("A"))))
                .isInstanceOf(ProductDomainException.class)
                .hasMessage("Coupon group market cannot be changed.");

        verify(couponGroupRepository, never()).save(any());
    }

    @Test
    void deletingCouponGroupDoesNotDeleteItsPromotionDefinitions() {
        final UUID id = UUID.randomUUID();
        final CouponGroup existing = CouponGroup.builder()
                .id(new CouponGroupId(id))
                .createdAt(NOW)
                .name("보존 쿠폰 정의 그룹")
                .priority(1)
                .policy(CouponGroupPolicy.REPLACE)
                .couponId(PromotionId.coupon("MUSINSA", "A"))
                .build();
        when(couponGroupRepository.findById(new CouponGroupId(id))).thenReturn(Optional.of(existing));

        service.deleteCouponGroup(id);

        verify(couponGroupRepository).delete(new CouponGroupId(id));
        verifyNoInteractions(promotionRepository);
    }

    private static PromotionInput promotion(
            final String code,
            final String name,
            final PromotionKind kind,
            final BenefitInput benefit,
            final List<ConditionInput> conditions) {
        return new PromotionInput("MUSINSA", code, name, kind, benefit, conditions);
    }

    private static BenefitInput fixedDiscount(final String amount) {
        return new BenefitInput(BenefitKind.DISCOUNT, AmountKind.FIXED,
                new BigDecimal(amount), null, null, null);
    }

    private static CouponGroupInput group(final String name, final List<String> codes) {
        return new CouponGroupInput("MUSINSA", name, 1, CouponGroupPolicy.REPLACE, codes);
    }
}
