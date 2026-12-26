package demo.outbox;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OutboxJsonTest {
    record Payload(UUID id, Instant time, BigDecimal price) {}

    @Test
    void preservesTimeAndAmountAndRejectsMalformedPayload() {
        var data = new Payload(UUID.randomUUID(), Instant.ofEpochSecond(1, 123), new BigDecimal("9.01"));
        assertEquals(data, OutboxJson.read(OutboxJson.write(data), Payload.class));
        assertNotNull(assertThrows(IllegalStateException.class, () -> OutboxJson.read("{", Payload.class)).getCause());
    }
}
