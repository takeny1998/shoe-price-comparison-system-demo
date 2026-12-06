package demo.opportunity.application.mapper;

import demo.opportunity.application.outbox.model.notification.NotificationEventPayload;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.opportunity.domain.entity.Profit;

public final class ProfitDataMapper {
    public NotificationEventPayload toNotificationPayload(final Profit profit) {
        return new NotificationEventPayload(profit.id(), profit.entryId(),
                profit.buyingProductId(), profit.buyingObservationId(), profit.sellingProductId(), profit.sellingObservationId(),
                profit.buyingPrice(), profit.sellingPrice());
    }

    public ProfitFindResult toResult(final Profit profit) {
        return new ProfitFindResult(profit.id(), profit.entryId(), profit.sellingMarketId(), profit.buyingMarketId(),
                profit.sellingPrice(), profit.buyingPrice(), profit.amount(), profit.createdAt());
    }
}
