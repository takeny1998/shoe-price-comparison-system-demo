package kr.system.reselling.shoes.service.product.domain;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Condition;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.integration.SagaConstants;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.CouponPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.exception.ProductNotFoundException;
import kr.system.reselling.shoes.service.product.domain.mapper.ProductDataMapper;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.member.MemberOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProfitCalculationRequest;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductProfitCalculationResponseMessagePublisher;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CouponGroupRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProductRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProfitCalculationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.PromotionRepository;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupId;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupPolicy;
import kr.system.reselling.shoes.service.product.domain.valueobject.DiscountBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.FixedAmount;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProductOption;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProductProfitCalculationRequestHelperTest {

    private static final Instant NOW = Instant.parse("2026-10-11T00:00:00Z");
    private static final UUID SAGA_ID = UUID.randomUUID();
    private static final UUID ARTICLE_ID = UUID.randomUUID();
    private static final UUID SIZE_ID = UUID.randomUUID();
    private static final ArticleVariant VARIANT = new ArticleVariant(ARTICLE_ID, SIZE_ID);

    private MemberOutboxHelper memberOutboxHelper;
    private ProductProfitCalculationResponseMessagePublisher responsePublisher;
    private ProductRepository productRepository;
    private ProfitCalculationRepository profitCalculationRepository;
    private PromotionRepository promotionRepository;
    private CouponGroupRepository couponGroupRepository;
    private ProductDomainService productDomainService;
    private ProductProfitCalculationRequestHelper helper;

    @BeforeEach
    void setUp() {
        memberOutboxHelper = mock(MemberOutboxHelper.class);
        responsePublisher = mock(ProductProfitCalculationResponseMessagePublisher.class);
        productRepository = mock(ProductRepository.class);
        profitCalculationRepository = mock(ProfitCalculationRepository.class);
        promotionRepository = mock(PromotionRepository.class);
        couponGroupRepository = mock(CouponGroupRepository.class);
        productDomainService = mock(ProductDomainService.class);
        helper = new ProductProfitCalculationRequestHelper(
                memberOutboxHelper,
                responsePublisher,
                productRepository,
                profitCalculationRepository,
                promotionRepository,
                couponGroupRepository,
                productDomainService,
                new ProductDataMapper(),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void cachedTerminalResponseIsReplayedBeforeAnyLookup() {
        final MemberOutboxMessage cached = MemberOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(SAGA_ID)
                .type(SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME)
                .payload("{}")
                .profitCalculationStatus(ProfitCalculationStatus.COMPLETED)
                .outboxStatus(OutboxStatus.COMPLETED)
                .createdAt(NOW)
                .build();
        when(memberOutboxHelper.getBySagaId(any(), any())).thenReturn(Optional.of(cached));

        helper.calculateProfit(request());

        verify(responsePublisher).publish(eq(cached), any());
        verifyNoInteractions(productRepository, profitCalculationRepository,
                promotionRepository, couponGroupRepository, productDomainService);
    }

    @Test
    void cachedPendingRequestDoesNotCalculateOrPublish() {
        final MemberOutboxMessage cached = MemberOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(SAGA_ID)
                .type(SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME)
                .payload("{}")
                .profitCalculationStatus(ProfitCalculationStatus.PENDING)
                .outboxStatus(OutboxStatus.STARTED)
                .createdAt(NOW)
                .build();
        when(memberOutboxHelper.getBySagaId(any(), any())).thenReturn(Optional.of(cached));

        helper.calculateProfit(request());

        verifyNoInteractions(responsePublisher, productRepository, profitCalculationRepository,
                promotionRepository, couponGroupRepository, productDomainService);
    }

    @Test
    void currentProductOptionsAndReplaceCouponDefinitionsFeedOneCalculationEvent() {
        final Promotion observed = coupon("OBSERVED", "1000");
        final Promotion replacement = coupon("REPLACEMENT", "2000");
        final Promotion policy = mock(Promotion.class);
        final PromotionId policyId = PromotionId.policy("MUSINSA", "GRADE_1");
        when(policy.getId()).thenReturn(policyId);
        final CouponGroup group = CouponGroup.builder()
                .id(new CouponGroupId(UUID.randomUUID()))
                .name("복원 그룹")
                .priority(1)
                .createdAt(NOW)
                .policy(CouponGroupPolicy.REPLACE)
                .couponId(observed.getId())
                .couponId(replacement.getId())
                .build();
        final Product buying = product("MUSINSA", "M-1", TradeType.BUYING,
                List.of(observed.getId(), policyId));
        final Product selling = product("POIZON", "P-1", TradeType.SELLING, List.of());
        final ProfitCalculationEvent event = new ProfitCalculationEvent(
                buying, selling, VARIANT, null, null, List.of(), NOW,
                List.of("No matching options."));
        when(memberOutboxHelper.getBySagaId(any(), any())).thenReturn(Optional.empty());
        when(productRepository.findByMarket(new ProductMarketId("MUSINSA", "M-1"), TradeType.BUYING))
                .thenReturn(Optional.of(buying));
        when(productRepository.findByMarket(new ProductMarketId("POIZON", "P-1"), TradeType.SELLING))
                .thenReturn(Optional.of(selling));
        when(couponGroupRepository.findAll()).thenReturn(List.of(group));
        when(promotionRepository.findAllByIds(any()))
                .thenReturn(List.of(observed, replacement));
        when(promotionRepository.findPolicies("MUSINSA")).thenReturn(List.of(policy));
        when(productDomainService.calculateProfit(
                eq(buying), eq(selling), eq(VARIANT), eq(request().condition()),
                anyList(), eq(List.of(policy)), eq(List.of(group)), eq(NOW)))
                .thenReturn(event);

        helper.calculateProfit(request());

        final ArgumentCaptor<List<PromotionId>> idsCaptor = ArgumentCaptor.forClass(List.class);
        verify(promotionRepository).findAllByIds(idsCaptor.capture());
        assertThat(idsCaptor.getValue()).containsExactlyInAnyOrder(
                observed.getId(), replacement.getId());
        final ArgumentCaptor<List<Promotion>> definitionsCaptor =
                ArgumentCaptor.forClass(List.class);
        verify(productDomainService).calculateProfit(
                eq(buying), eq(selling), eq(VARIANT), eq(request().condition()),
                definitionsCaptor.capture(), eq(List.of(policy)), eq(List.of(group)), eq(NOW));
        assertThat(definitionsCaptor.getValue()).containsExactlyInAnyOrder(observed, replacement, policy);
        final ArgumentCaptor<MemberEventPayload> payloadCaptor =
                ArgumentCaptor.forClass(MemberEventPayload.class);
        verify(memberOutboxHelper).saveResponseOutboxMessage(payloadCaptor.capture());
        assertThat(payloadCaptor.getValue().sagaId()).isEqualTo(SAGA_ID);
        assertThat(payloadCaptor.getValue().profitCalculationStatus())
                .isEqualTo(ProfitCalculationStatus.FAILED);
        assertThat(payloadCaptor.getValue().failureMessages()).containsExactly("No matching options.");
    }

    @Test
    void missingCurrentProductStopsBeforePromotionLookupAndCalculation() {
        when(productRepository.findByMarket(new ProductMarketId("MUSINSA", "M-1"), TradeType.BUYING))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> helper.calculateProfit(request()))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Buying Product not found");

        verifyNoInteractions(promotionRepository, couponGroupRepository, productDomainService);
        verify(productRepository, never()).findByMarket(any(), eq(TradeType.SELLING));
    }

    private static ProfitCalculationRequest request() {
        return new ProfitCalculationRequest(
                SAGA_ID,
                "MUSINSA", "M-1",
                "POIZON", "P-1",
                ARTICLE_ID, SIZE_ID,
                Condition.ALL);
    }

    private static Product product(
            final String marketCode,
            final String marketProductCode,
            final TradeType tradeType,
            final List<PromotionId> promotionIds) {
        return Product.builder()
                .id(new ProductId(UUID.randomUUID()))
                .marketId(new ProductMarketId(marketCode, marketProductCode))
                .tradeType(tradeType)
                .options(List.of(new ProductOption(
                        new ObservationOptionId(UUID.randomUUID()),
                        Set.of(VARIANT),
                        new Money(new BigDecimal("100000")),
                        promotionIds)))
                .build();
    }

    private static CouponPromotion coupon(final String code, final String amount) {
        return CouponPromotion.builder()
                .id(PromotionId.coupon("MUSINSA", code))
                .name(code)
                .benefit(new DiscountBenefit(new FixedAmount(
                        new Money(new BigDecimal(amount)))))
                .build();
    }
}
