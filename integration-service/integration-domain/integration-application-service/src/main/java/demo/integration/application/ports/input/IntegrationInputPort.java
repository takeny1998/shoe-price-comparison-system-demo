package demo.integration.application.ports.input;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationInputPort {
    record Start(UUID eventId, UUID observationId, long revision, String marketCode, String marketProductCode,
                 String tradeType, UUID entryId, BigDecimal price, Instant observedAt, Instant validUntil) {}
    record IntegrationView(UUID integrationId, UUID trackingId, UUID sagaId, String status, String sagaStatus,
                           List<String> failures) {}

    IntegrationView start(Start input);
    Optional<IntegrationView> find(UUID integrationId);
}
