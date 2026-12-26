package demo.collection.application.outbox.model.replacement;

import demo.common.domain.valueobject.TradeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ProductReplacementEventPayload(UUID productId, UUID collectionId, UUID itemId, String marketCode,
                                             TradeType tradeType, BigDecimal price, long revision,
                                             Instant collectedAt, Instant validUntil) {}
