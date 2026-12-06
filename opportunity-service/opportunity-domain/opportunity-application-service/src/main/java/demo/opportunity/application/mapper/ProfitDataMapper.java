package demo.opportunity.application.mapper;

import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;
import demo.opportunity.domain.entity.Profit;
import java.util.UUID;

public final class ProfitDataMapper {
    public NotificationOutboxMessage toNotification(final UUID flowId, final UUID sagaId, final Profit profit) {
        return new NotificationOutboxMessage(UUID.randomUUID(), flowId, sagaId, profit);
    }

    public ProfitFindResult toResult(final Profit profit) {
        return new ProfitFindResult(profit.id(), profit.entryId(), profit.sellingMarketId(), profit.buyingMarketId(),
                profit.sellingPrice(), profit.buyingPrice(), profit.amount(), profit.createdAt());
    }
}
