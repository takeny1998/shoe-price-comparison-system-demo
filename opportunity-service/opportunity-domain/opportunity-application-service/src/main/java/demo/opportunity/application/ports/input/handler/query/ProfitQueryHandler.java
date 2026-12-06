package demo.opportunity.application.ports.input.handler.query;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;
import java.util.List;

public interface ProfitQueryHandler {
    List<ProfitFindResult> find(ProfitQuery query);

    record ProfitQuery(CatalogEntryId entryId) {}

    record ProfitFindResult(ProfitId id, CatalogEntryId entryId, ProductMarketId sellingMarket, ProductMarketId buyingMarket,
                        Money sellingPrice, Money buyingPrice, Money amount, Instant releasedAt) {}
}
