package demo.market.application.ports.input.handler.query;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.domain.valueobject.ProfitId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public interface ProfitQueryHandler {
    List<ProfitFindResult> find(@NotNull @Valid ProfitQuery query);

    record ProfitQuery(@RequiredId ItemId itemId) {}

    record ProfitFindResult(ProfitId id, ItemId itemId, String buyingMarketCode, String sellingMarketCode,
                            Money buyingPrice, Money sellingPrice, Money amount, Instant createdAt) {}
}
