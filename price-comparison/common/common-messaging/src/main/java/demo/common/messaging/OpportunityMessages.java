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
public final class OpportunityMessages {
    @Builder
    public record ContributionRequest(UUID replacementId, UUID productId, UUID itemId, String marketCode,
                                      String tradeType, BigDecimal price, long revision, Instant collectedAt, Instant validUntil) {}

    @Builder
    public record CancellationRequest(UUID replacementId) {}

    @Builder
    public record ContributionResponse(UUID replacementId, @Nullable UUID updateId, String status, List<String> failures) {
        public ContributionResponse {
            failures = List.copyOf(failures);
        }
    }

    @Builder
    public record ReleaseRequest(UUID replacementId) {}
}
