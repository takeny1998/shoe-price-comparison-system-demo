package demo.opportunity.application.ports.input;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ProductMarketId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public interface ProfitQueryHandler {
    List<ProfitResult> find(ProfitQuery query);

    record ProfitQuery(CatalogEntryId entryId) {
        public ProfitQuery {
            Objects.requireNonNull(entryId);
        }
    }

    record ProfitResult(ProfitId id, CatalogEntryId entryId, ProductMarketId sellingMarket, ProductMarketId buyingMarket,
                        Money sellingPrice, Money buyingPrice, Money amount, Instant releasedAt) {}
}
