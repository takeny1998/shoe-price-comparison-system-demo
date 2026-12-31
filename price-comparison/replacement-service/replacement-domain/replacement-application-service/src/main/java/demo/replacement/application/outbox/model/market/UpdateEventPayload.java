package demo.replacement.application.outbox.model.market;

import demo.common.domain.valueobject.TradeType;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Builder
public record UpdateEventPayload(
        UUID replacementId,

        UUID productId,

        UUID itemId,

        String marketCode,

        TradeType tradeType,

        BigDecimal price,

        long revision,

        Instant collectedAt,

        Instant validUntil) {}
