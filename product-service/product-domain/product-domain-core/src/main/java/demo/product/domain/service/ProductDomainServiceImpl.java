package demo.product.domain.service;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.event.IntegrationAcceptedEvent;
import demo.product.domain.event.IntegrationApprovalEvent;
import demo.product.domain.event.IntegrationFailedEvent;
import demo.product.domain.event.ObservationCreatedEvent;
import demo.common.domain.valueobject.IntegrationApprovalStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class ProductDomainServiceImpl implements ProductDomainService {
    private final Clock clock;

    public ProductDomainServiceImpl(Clock clock) {
        this.clock = clock;
    }

    @Override
    public ObservationCreatedEvent acceptCollection(Product product, Observation current, Observation incoming,
                                                     CatalogEntryId entryId, TradeType requestedTradeType) {
        product.requireTradeType(requestedTradeType);
        var now = clock.instant();
        Observation accepted = incoming.initialize(now, entryId);
        Product updated = current == null || accepted.observedAt().isAfter(current.observedAt())
                ? product.changeCurrentObservation(accepted.id()) : product;
        return new ObservationCreatedEvent(updated, accepted, now);
    }

    @Override
    public IntegrationApprovalEvent acceptIntegration(Product product, Observation requested, ObservationId observationId,
                                                       long revision, ProductMarketId marketId, IntegrationId integrationId,
                                                       Instant integratedAt) {
        ArrayList<String> failures = new ArrayList<String>();
        if (product == null || requested == null || !product.isCurrent(observationId)) {
            failures.add("STALE_ID");
        }
        if (requested != null && requested.revision() != revision) {
            failures.add("STALE_REVISION");
        }
        var now = clock.instant();
        IntegrationApproval approval = IntegrationApproval.create(observationId, marketId, requested == null ? null : requested.observedAt(),
                integrationId, integratedAt, failures.isEmpty() ? IntegrationApprovalStatus.APPROVED : IntegrationApprovalStatus.FAILED, now);
        return failures.isEmpty() ? new IntegrationAcceptedEvent(approval, now)
                : new IntegrationFailedEvent(approval, List.copyOf(failures), now);
    }

    @Override
    public Money calculateProfit(Money buy, Money sell, Integer gradeLevel) {
        long discount = switch (gradeLevel) {
            case 0 -> 0;
            case 1 -> 2000;
            case 2 -> 5000;
            case null, default -> throw new IllegalArgumentException("지원하는 합성 등급은 0, 1, 2입니다.");
        };
        return new Money(sell.amount().subtract(buy.amount().subtract(BigDecimal.valueOf(discount)).max(BigDecimal.ZERO)));
    }
}
