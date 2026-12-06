package demo.product.domain;

import demo.product.domain.exception.ProductDomainException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.event.IntegrationAcceptedEvent;
import demo.product.domain.event.IntegrationApprovalEvent;
import demo.product.domain.event.IntegrationCancelledEvent;
import demo.product.domain.event.IntegrationFailedEvent;
import demo.product.domain.valueobject.IntegrationApprovalStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public final class ProductDomainServiceImpl implements ProductDomainService {
    private final Clock clock;

    @Override
    public Observation acceptCollection(final Product product, final Optional<Observation> current,
                                        final ObservationId observationId, final Money price,
                                        final Instant observedAt, final Instant validUntil) {
        if (current.filter(observation -> !observedAt.isAfter(observation.observedAt())).isPresent()) {
            throw new ProductDomainException("현재 관측보다 최신 관측만 수용할 수 있습니다.");
        }
        final Observation observation = new Observation(
                observationId, product.id(), price, observedAt, validUntil, clock.instant(), 0, Optional.empty());
        product.changeCurrentObservation(observation.id());
        return observation;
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
        final IntegrationApprovalStatus status = failures.isEmpty()
                ? IntegrationApprovalStatus.APPROVED : IntegrationApprovalStatus.FAILED;
        final Instant createdAt = clock.instant();
        final IntegrationApproval approval = IntegrationApproval.create(incoming.integrationId(), product.id(),
                observation.id(), incoming.revision(), status, createdAt);
        if (!failures.isEmpty()) {
            return new IntegrationFailedEvent(approval, createdAt, failures);
        }
        return new IntegrationAcceptedEvent(approval, createdAt);
    }

    @Override
    public IntegrationApprovalEvent cancelIntegration(final IntegrationApproval approval) {
        if (approval.status() != IntegrationApprovalStatus.APPROVED) {
            approval.updateStatus(IntegrationApprovalStatus.FAILED);
            return new IntegrationFailedEvent(approval, clock.instant(), List.of("승인된 통합 회차만 취소할 수 있습니다."));
        }
        approval.updateStatus(IntegrationApprovalStatus.CANCELLED);
        return new IntegrationCancelledEvent(approval, clock.instant());
    }

    @Override
    public Money calculateProfit(final Money buyingPrice, final Money sellingPrice, final MembershipGrade grade) {
        return sellingPrice.subtract(calculateBuyingPrice(buyingPrice, grade));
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
