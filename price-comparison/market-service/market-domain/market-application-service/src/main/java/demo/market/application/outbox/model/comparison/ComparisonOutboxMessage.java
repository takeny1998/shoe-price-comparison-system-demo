package demo.market.application.outbox.model.comparison;

import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;

import lombok.Builder;

@Builder
public record ComparisonOutboxMessage(UpdateId updateId, OutboxStatus outboxStatus) {
    public ComparisonOutboxMessage withOutboxStatus(final OutboxStatus next) {
        return ComparisonOutboxMessage.builder().updateId(updateId).outboxStatus(next).build();
    }
}
