package demo.opportunity.application.mapper;

import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.opportunity.domain.entity.Profit;

public final class ProfitDataMapper {
    public ProfitFindResult toResult(final Profit profit) {
        return new ProfitFindResult(profit.id(), profit.entryId(), profit.sellingMarketCode(), profit.buyingMarketCode(),
                profit.sellingPrice(), profit.buyingPrice(), profit.amount(), profit.createdAt());
    }
}
