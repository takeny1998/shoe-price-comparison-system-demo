package demo.product.domain.service;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.event.ObservationCreatedEvent;
import demo.product.domain.event.IntegrationApprovalEvent;

import java.time.Instant;

public interface ProductDomainService {
    ObservationCreatedEvent acceptCollection(Product product, Observation current, Observation incoming, CatalogEntryId entryId, TradeType requestedTradeType);

    IntegrationApprovalEvent acceptIntegration(Product product, Observation requested, ObservationId observationId, long revision,
                             ProductMarketId marketId, IntegrationId integrationId, Instant integratedAt);

    Money calculateProfit(Money buy, Money sell, Integer gradeLevel);
}
