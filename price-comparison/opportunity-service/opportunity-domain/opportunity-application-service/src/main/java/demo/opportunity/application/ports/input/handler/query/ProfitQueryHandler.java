package demo.opportunity.application.ports.input.handler.query;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;
import java.util.List;

public interface ProfitQueryHandler {
    List<ProfitFindResult> find(ProfitQuery query);

    record ProfitQuery(ItemId entryId) {}

    record ProfitFindResult(ProfitId id, ItemId entryId, String sellingMarketCode, String buyingMarketCode,
                        Money sellingPrice, Money buyingPrice, Money amount, Instant releasedAt) {}
}
