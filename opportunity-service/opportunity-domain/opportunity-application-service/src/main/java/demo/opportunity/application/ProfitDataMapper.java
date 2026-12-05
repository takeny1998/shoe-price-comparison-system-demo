package demo.opportunity.application;

import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitResult;
import demo.opportunity.domain.entity.Profit;

final class ProfitDataMapper {
    ProfitResult toResult(final Profit profit) {
        return new ProfitResult(profit.id(), profit.entryId(), profit.sellingMarketId(), profit.buyingMarketId(),
                profit.sellingPrice(), profit.buyingPrice(), profit.amount(), profit.createdAt());
    }
}
