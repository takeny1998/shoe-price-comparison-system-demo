package demo.common.messaging;

import org.jspecify.annotations.Nullable;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Builder;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MarketMessages {
    @Builder
    public record UpdateRequest(UUID replacementId, UUID productId, UUID itemId, String marketCode,
                                      String tradeType, BigDecimal price, long revision, Instant collectedAt, Instant validUntil) {}

    @Builder
    public record CancellationRequest(UUID replacementId) {}

    @Builder
    public record UpdateResponse(UUID replacementId, @Nullable UUID updateId, String status, List<String> failures) {
        public UpdateResponse {
            failures = List.copyOf(failures);
        }
    }

    @Builder
    public record ConfirmRequest(UUID replacementId) {}
}
