package demo.market.application.outbox.model.comparison;

import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;

public record ComparisonOutboxMessage(UpdateId updateId, OutboxStatus outboxStatus) {
    public ComparisonOutboxMessage withOutboxStatus(final OutboxStatus next) {
        return new ComparisonOutboxMessage(updateId, next);
    }
}
