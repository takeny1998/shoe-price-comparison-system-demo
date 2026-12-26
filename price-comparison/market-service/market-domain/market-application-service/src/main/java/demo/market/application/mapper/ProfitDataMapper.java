package demo.market.application.mapper;

import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.market.domain.entity.Profit;
import java.time.Instant;

public final class ProfitDataMapper {
    public ProfitFindResult toResult(final Profit profit, final Instant createdAt) {
        return new ProfitFindResult(profit.id(), profit.itemId(), profit.buyingMarketCode(), profit.sellingMarketCode(),
                profit.buyingPrice(), profit.sellingPrice(), profit.amount(), createdAt);
    }
}
