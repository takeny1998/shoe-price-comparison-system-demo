package demo.market.dataaccess.mapper;

import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.dataaccess.entity.ComparisonOutboxEntity;
import demo.market.domain.valueobject.UpdateId;

public final class ComparisonOutboxDataAccessMapper {
    public ComparisonOutboxEntity toEntity(final ComparisonOutboxMessage message) {
        return new ComparisonOutboxEntity(message.updateId().value(), message.outboxStatus());
    }

    public ComparisonOutboxMessage toDomain(final ComparisonOutboxEntity entity) {
        return new ComparisonOutboxMessage(new UpdateId(entity.updateId()), entity.outboxStatus());
    }
}
