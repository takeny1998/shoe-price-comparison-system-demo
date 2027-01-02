package demo.market.dataaccess.outbox.mapper;

import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.dataaccess.outbox.entity.ComparisonOutboxEntity;
import demo.market.domain.valueobject.UpdateId;

import org.springframework.stereotype.Component;

@Component
public final class ComparisonOutboxDataAccessMapper {
    public ComparisonOutboxEntity toEntity(final ComparisonOutboxMessage message) {
        return new ComparisonOutboxEntity(message.updateId().value(), message.outboxStatus());
    }

    public ComparisonOutboxMessage toDomain(final ComparisonOutboxEntity entity) {
        return ComparisonOutboxMessage.builder()
                .updateId(new UpdateId(entity.updateId()))
                .outboxStatus(entity.outboxStatus())
                .build();
    }
}
