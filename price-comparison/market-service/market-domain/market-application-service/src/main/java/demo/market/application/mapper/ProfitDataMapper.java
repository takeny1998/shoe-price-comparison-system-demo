package demo.market.application.mapper;

import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.market.domain.entity.Profit;

public final class ProfitDataMapper {
    public ProfitFindResult toResult(final Profit profit) {
        return new ProfitFindResult(profit.id(), profit.entryId(), profit.sellingMarketCode(), profit.buyingMarketCode(),
                profit.sellingPrice(), profit.buyingPrice(), profit.amount(), profit.createdAt());
    }
}
