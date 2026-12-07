package demo.opportunity.application.mapper;

import demo.opportunity.application.outbox.model.notification.NotificationEventPayload;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.opportunity.domain.entity.Profit;

public final class ProfitDataMapper {
    public NotificationEventPayload toNotificationPayload(final Profit profit) {
        return NotificationEventPayload.builder()
                .profitId(profit.id())
                .entryId(profit.entryId())
                .buyingProductId(profit.buyingProductId())
                .buyingObservationId(profit.buyingObservationId())
                .sellingProductId(profit.sellingProductId())
                .sellingObservationId(profit.sellingObservationId())
                .buyingPrice(profit.buyingPrice())
                .sellingPrice(profit.sellingPrice())
                .build();
    }

    public ProfitFindResult toResult(final Profit profit) {
        return new ProfitFindResult(profit.id(), profit.entryId(), profit.sellingMarketId(), profit.buyingMarketId(),
                profit.sellingPrice(), profit.buyingPrice(), profit.amount(), profit.createdAt());
    }
}
