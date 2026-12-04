package kr.system.reselling.shoes.service.product.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.saga.integration.SagaConstants;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.ProfitCalculation;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.exception.ProductNotFoundException;
import kr.system.reselling.shoes.service.product.domain.mapper.ProductDataMapper;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.member.MemberOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProfitCalculationRequest;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductProfitCalculationResponseMessagePublisher;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CouponGroupRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProductRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProfitCalculationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.PromotionRepository;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ProductProfitCalculationRequestHelper {

    private final MemberOutboxHelper memberOutboxHelper;
    private final ProductProfitCalculationResponseMessagePublisher responsePublisher;
    private final ProductRepository productRepository;
    private final ProfitCalculationRepository profitCalculationRepository;
    private final PromotionRepository promotionRepository;
    private final CouponGroupRepository couponGroupRepository;
    private final ProductDomainService productDomainService;
    private final ProductDataMapper productDataMapper;
    private final Clock clock;

    @Transactional
    public void calculateProfit(final @NonNull ProfitCalculationRequest request) {
        final Optional<MemberOutboxMessage> cached = memberOutboxHelper.getBySagaId(
                request.sagaId(), SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME);
        if (cached.isPresent()) {
            if (cached.get().getProfitCalculationStatus() != ProfitCalculationStatus.PENDING) {
                responsePublisher.publish(
                        cached.get(), memberOutboxHelper::updateOutboxMessage);
            }
            return;
        }

        final ProductMarketId buyingMarketId = productDataMapper.toProductMarketId(
                request.buyingMarketCode(), request.buyingMarketProductCode());
        final ProductMarketId sellingMarketId = productDataMapper.toProductMarketId(
                request.sellingMarketCode(), request.sellingMarketProductCode());
        final ArticleVariant articleVariant =
                productDataMapper.toArticleVariant(request.articleId(), request.sizeId());
        final var condition = request.condition();
        final Product buyingProduct = productRepository.findByMarket(
                        buyingMarketId, TradeType.BUYING)
                .orElseThrow(() -> new ProductNotFoundException("Buying Product not found"));
        final Product sellingProduct = productRepository.findByMarket(
                        sellingMarketId, TradeType.SELLING)
                .orElseThrow(() -> new ProductNotFoundException("Selling Product not found"));
        final List<PromotionId> observedIds = java.util.stream.Stream.of(buyingProduct, sellingProduct)
                .flatMap(product -> product.getOptions().stream())
                .filter(option -> option.articleVariants().contains(articleVariant))
                .flatMap(option -> option.promotionIds().stream())
                .distinct().toList();
        final List<CouponGroup> groups = observedIds.isEmpty() ? List.of() : couponGroupRepository.findAll();
        final List<PromotionId> ids = java.util.stream.Stream.concat(observedIds.stream(), groups.stream()
                        .filter(group -> observedIds.stream().anyMatch(group::replaces))
                        .flatMap(group -> group.getCouponIds().stream()))
                .distinct().toList();
        final List<Promotion> policies = promotionRepository.findPolicies(buyingMarketId.marketCode());
        final List<PromotionId> missingIds = ids.stream()
                .filter(id -> policies.stream().noneMatch(promotion -> promotion.getId().equals(id)))
                .toList();
        final List<Promotion> definitions = new java.util.ArrayList<>(policies);
        definitions.addAll(promotionRepository.findAllByIds(missingIds));
        if (ids.stream().anyMatch(id -> definitions.stream()
                .noneMatch(promotion -> promotion.getId().equals(id)))) {
            throw new IllegalStateException("Referenced Promotions could not be restored");
        }
        final ProfitCalculationEvent event = productDomainService.calculateProfit(
                buyingProduct,
                sellingProduct,
                articleVariant,
                condition,
                definitions,
                policies,
                groups,
                clock.instant());
        final ProfitCalculation calculation = ProfitCalculation.fromEvent(event, request.condition());
        profitCalculationRepository.save(calculation);
        memberOutboxHelper.saveResponseOutboxMessage(
                productDataMapper.toMemberEventPayload(request, calculation));
    }

}
