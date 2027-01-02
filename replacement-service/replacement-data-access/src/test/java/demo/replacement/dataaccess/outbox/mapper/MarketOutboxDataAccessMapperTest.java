package demo.replacement.dataaccess.outbox.mapper;

import static org.junit.jupiter.api.Assertions.*;

import demo.outbox.OutboxStatus;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.saga.SagaStatus;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

class MarketOutboxDataAccessMapperTest {
    @Test
    void keepsSagaAndPublicationIndependent() {
        MarketOutboxDataAccessMapper mapper = new MarketOutboxDataAccessMapper();
        MarketOutboxMessage input =
                MarketOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(UUID.randomUUID())
                        .sagaId(UUID.randomUUID())
                        .replacementId(UUID.randomUUID())
                        .createdAt(Instant.EPOCH)
                        .type(MarketOutboxMessage.UPDATE)
                        .payload("{}")
                        .updateId(UUID.randomUUID())
                        .sagaStatus(SagaStatus.COMPENSATING)
                        .outboxStatus(OutboxStatus.COMPLETED)
                        .build();
        assertEquals(input, mapper.toDomain(mapper.toEntity(input)));
    }
}
