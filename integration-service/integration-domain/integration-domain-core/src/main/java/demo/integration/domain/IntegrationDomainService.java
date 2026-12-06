package demo.integration.domain;

import java.time.Instant;
import demo.common.domain.Money;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.TradeType;
import demo.common.domain.ProductMarketId;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.integration.domain.entity.Integration;
import java.util.List;

public interface IntegrationDomainService {
    Integration createIntegration(ProductId productId, ObservationId observationId, long revision,
                                  ProductMarketId market, TradeType tradeType, CatalogEntryId entryId,
                                  Money price, Instant observedAt, Instant validUntil);

    void approveIntegration(Integration integration);

    void startIntegrationCancellation(Integration integration, List<String> failures);
}
