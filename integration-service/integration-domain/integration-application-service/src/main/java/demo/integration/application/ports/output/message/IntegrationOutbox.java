package demo.integration.application.ports.output.message;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutbox {
    sealed interface Payload permits Contribute, Approve, Cancel, Release {
        UUID sagaId();
        UUID integrationId();
    }
    record Contribute(UUID sagaId, UUID integrationId, UUID observationId, long revision, String marketCode,
                      String marketProductCode, UUID entryId, BigDecimal sellingPrice, BigDecimal buyingPrice,
                      Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}
    record Approve(UUID sagaId, UUID integrationId, String marketCode, String marketProductCode,
                   UUID observationId, long revision, Instant integratedAt) implements Payload {}
    record Cancel(UUID sagaId, UUID integrationId) implements Payload {}
    record Release(UUID sagaId, UUID integrationId) implements Payload {}

    Optional<Payload> next();
    void delivered(Payload payload);
}
