package demo.product.application.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ObservationView(UUID observationId, UUID entryId, String marketCode, String marketProductCode,
                              String bindingText, String tradeType, BigDecimal price, boolean inStock, long revision,
                              Instant observedAt, Instant validUntil, Instant createdAt) {}
