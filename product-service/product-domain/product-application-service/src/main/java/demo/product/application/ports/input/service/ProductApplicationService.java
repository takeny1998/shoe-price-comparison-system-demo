package demo.product.application.ports.input.service;

import demo.product.application.model.ObservationView;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ProductApplicationService {
    record Observe(UUID eventId, String marketCode, String marketProductCode, String tradeType, String bindingText,
                   BigDecimal price, boolean inStock, Instant observedAt, Instant validUntil) {}

    ObservationView observe(Observe input);
    Optional<ObservationView> interpretation(UUID observationId);
    Optional<ObservationView> current(String marketCode, String marketProductCode);
}
