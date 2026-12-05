package demo.product.domain;

import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.valueobject.IntegrationApprovalStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class ProductDomainServiceImpl implements ProductDomainService {
    private final Clock clock;

    public ProductDomainServiceImpl(final Clock clock) {
        this.clock = clock;
    }

    @Override
    public Observation acceptCollection(final Product product, final Observation current,
                                        final ObservationId observationId, final Money price,
                                        final Instant observedAt, final Instant validUntil) {
        if (current != null && !observedAt.isAfter(current.observedAt())) {
            throw new IllegalStateException("현재 관측보다 최신 관측만 수용할 수 있습니다.");
        }
        final Observation observation = new Observation(
                observationId, product.id(), price, observedAt, validUntil, clock.instant(), 0, null);
        product.changeCurrentObservation(observation.id());
        return observation;
    }

    @Override
    public ApprovalResult acceptIntegration(
            final Product product, final Observation observation, final IncomingIntegration incoming) {
        final List<String> failures = new ArrayList<>();
        if (!product.isCurrent(incoming.observationId())) {
            failures.add("요청한 관측이 현재 관측이 아닙니다.");
        }
        if (observation.revision() != incoming.revision()) {
            failures.add("관측 해석 Revision이 일치하지 않습니다.");
        }
        final IntegrationApprovalStatus status = failures.isEmpty()
                ? IntegrationApprovalStatus.APPROVED : IntegrationApprovalStatus.FAILED;
        return new ApprovalResult(IntegrationApproval.create(incoming.integrationId(), product.id(),
                observation.id(), incoming.revision(), status, clock.instant()), failures);
    }

    @Override
    public ApprovalResult cancelIntegration(final IntegrationApproval approval) {
        if (approval.status() != IntegrationApprovalStatus.APPROVED) {
            approval.updateStatus(IntegrationApprovalStatus.FAILED);
            return new ApprovalResult(approval, List.of("승인된 통합 회차만 취소할 수 있습니다."));
        }
        approval.updateStatus(IntegrationApprovalStatus.CANCELLED);
        return new ApprovalResult(approval, List.of());
    }

    @Override
    public Money calculateProfit(final Money buyingPrice, final Money sellingPrice, final int gradeLevel) {
        return sellingPrice.subtract(calculateBuyingPrice(buyingPrice, gradeLevel));
    }

    @Override
    public Money calculateBuyingPrice(final Money basePrice, final int gradeLevel) {
        final BigDecimal discount = switch (gradeLevel) {
            case 0 -> BigDecimal.ZERO;
            case 1 -> new BigDecimal("2000");
            case 2 -> new BigDecimal("5000");
            default -> throw new IllegalArgumentException("지원하지 않는 회원 등급입니다.");
        };
        return new Money(basePrice.amount().subtract(discount).max(BigDecimal.ZERO));
    }
}
