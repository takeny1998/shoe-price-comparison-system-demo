package demo.replacement.dataaccess.mapper;

import demo.outbox.OutboxStatus;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.saga.SagaStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MarketOutboxDataAccessMapperTest {
    @Test
    void keepsSagaAndPublicationIndependent() {
        var mapper = new MarketOutboxDataAccessMapper();
        var input = new MarketOutboxMessage(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), Instant.EPOCH, MarketOutboxMessage.UPDATE, "{}", UUID.randomUUID(),
                SagaStatus.COMPENSATING, OutboxStatus.COMPLETED);
        assertEquals(input, mapper.toDomain(mapper.toEntity(input)));
    }
}
