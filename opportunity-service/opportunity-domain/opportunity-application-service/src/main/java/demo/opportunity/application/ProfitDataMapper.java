package demo.opportunity.application;

import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitResult;
import demo.opportunity.application.ports.output.ProfitNotificationOutbox.NotificationOutboxMessage;
import demo.opportunity.domain.entity.Profit;
import java.util.UUID;

final class ProfitDataMapper {
    NotificationOutboxMessage toNotification(final UUID flowId, final UUID sagaId, final Profit profit) {
        return new NotificationOutboxMessage(UUID.randomUUID(), flowId, sagaId, profit);
    }

    ProfitResult toResult(final Profit profit) {
        return new ProfitResult(profit.id(), profit.entryId(), profit.sellingMarketId(), profit.buyingMarketId(),
                profit.sellingPrice(), profit.buyingPrice(), profit.amount(), profit.createdAt());
    }
}
