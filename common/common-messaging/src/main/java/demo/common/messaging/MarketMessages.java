package demo.common.messaging;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.NoArgsConstructor;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MarketMessages {
    @Builder
    public record UpdateRequest(
            UUID replacementId,

            UUID productId,

            UUID itemId,

            String marketCode,

            String tradeType,

            BigDecimal price,

            long revision,

            Instant collectedAt,

            Instant validUntil) {}

    @Builder
    public record CancellationRequest(UUID replacementId) {}

    @Builder
    public record UpdateResponse(UUID replacementId, @Nullable UUID updateId, String status, List<String> failures) {
        public UpdateResponse {
            if (failures != null) {
                failures = Collections.unmodifiableList(new ArrayList<>(failures));
            }
        }
    }

    @Builder
    public record ConfirmRequest(UUID replacementId) {}

    @Builder
    public record ProfitFound(UUID profitId, BigDecimal buyingPrice, BigDecimal sellingPrice) {}
}
