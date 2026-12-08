package demo.product.domain;

import demo.product.domain.exception.ProductDomainException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.event.IntegrationAcceptedEvent;
import demo.product.domain.event.IntegrationApprovalEvent;
import demo.product.domain.event.IntegrationCancelledEvent;
import demo.product.domain.event.IntegrationFailedEvent;
import demo.product.domain.event.ObservationCreatedEvent;
import demo.product.domain.event.ProfitCalculationEvent;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public final class ProductDomainServiceImpl implements ProductDomainService {
    private final Clock clock;

    @Override
    public ObservationCreatedEvent acceptCollection(final Product product, final Observation observation,
                                                     final Optional<Observation> current) {
        if (!product.productId().equals(observation.productId())) {
            throw new ProductDomainException("관측이 해당 상품에 속하지 않습니다.");
        }
        if (current.filter(previous -> !observation.observedAt().isAfter(previous.observedAt())).isPresent()) {
            throw new ProductDomainException("현재 관측보다 최신 관측만 수용할 수 있습니다.");
        }
        final Instant createdAt = clock.instant();
        observation.initialize(createdAt);
        product.changeCurrentObservation(observation.id());
        return ObservationCreatedEvent.builder()
                .observation(observation)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public IntegrationApprovalEvent acceptIntegration(
            final Product product, final Observation observation, final IncomingIntegration incoming) {
        final List<String> failures = new ArrayList<>();
        if (!product.isCurrent(observation.id())) {
            failures.add("요청한 관측이 현재 관측이 아닙니다.");
        }
        if (observation.revision() != incoming.revision()) {
            failures.add("관측 해석 Revision이 일치하지 않습니다.");
        }
        final Instant createdAt = clock.instant();
        if (!failures.isEmpty()) {
            final IntegrationApproval rejected = product.constructApproval(
                    observation, incoming.integrationId(), incoming.revision(), IntegrationApprovalStatus.FAILED, createdAt);
            return IntegrationFailedEvent.builder()
                    .approval(rejected)
                    .failureMessages(failures)
                    .createdAt(createdAt)
                    .build();
        }
        final IntegrationApproval approved = product.constructApproval(
                observation, incoming.integrationId(), incoming.revision(), IntegrationApprovalStatus.APPROVED, createdAt);
        return IntegrationAcceptedEvent.builder()
                .approval(approved)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public IntegrationApprovalEvent cancelIntegration(final IntegrationApproval approval) {
        final Instant createdAt = clock.instant();
        final List<String> failureMessages = new ArrayList<>();
        if (approval.status() != IntegrationApprovalStatus.APPROVED) {
            failureMessages.add("승인된 통합 회차만 취소할 수 있습니다.");
        }
        if (!failureMessages.isEmpty()) {
            approval.updateStatus(IntegrationApprovalStatus.FAILED);
            return IntegrationFailedEvent.builder()
                    .approval(approval)
                    .createdAt(createdAt)
                    .failureMessages(failureMessages)
                    .build();
        }
        approval.updateStatus(IntegrationApprovalStatus.CANCELLED);
        return IntegrationCancelledEvent.builder()
                .approval(approval)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public ProfitCalculationEvent calculateProfit(final Optional<Money> buyingPrice, final Optional<Money> sellingPrice,
                                                   final MembershipGrade grade) {
        final List<String> failureMessages = new ArrayList<>();
        if (buyingPrice.isEmpty() || sellingPrice.isEmpty()) {
            failureMessages.add("견적 근거가 되는 관측을 찾을 수 없습니다.");
        }
        if (!failureMessages.isEmpty()) {
            return ProfitCalculationEvent.builder()
                    .profit(Optional.empty()).failureMessages(failureMessages).build();
        }
        final Money profit = sellingPrice.get().subtract(calculateBuyingPrice(buyingPrice.get(), grade));
        return ProfitCalculationEvent.builder().profit(Optional.of(profit)).failureMessages(List.of()).build();
    }

    @Override
    public Money calculateBuyingPrice(final Money basePrice, final MembershipGrade grade) {
        final BigDecimal discount = switch (grade) {
            case LEVEL_0 -> BigDecimal.ZERO;
            case LEVEL_1 -> new BigDecimal("2000");
            case LEVEL_2 -> new BigDecimal("5000");
        };
        return new Money(basePrice.amount().subtract(discount).max(BigDecimal.ZERO));
    }
}
