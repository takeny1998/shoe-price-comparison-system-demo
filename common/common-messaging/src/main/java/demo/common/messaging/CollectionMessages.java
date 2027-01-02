package demo.common.messaging;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CollectionMessages {
    @Builder
    public record ReplacementRequest(
            UUID productId,

            UUID collectionId,

            UUID itemId,

            String marketCode,

            String tradeType,

            BigDecimal price,

            long revision,

            Instant collectedAt,

            Instant validUntil) {}

    @Builder
    public record ApprovalRequest(UUID replacementId, UUID collectionId, long revision, boolean cancellation) {}

    @Builder
    public record ApprovalResponse(UUID replacementId, String status, boolean cancellation, List<String> failures) {
        public ApprovalResponse {
            if (failures != null) {
                failures = Collections.unmodifiableList(new ArrayList<>(failures));
            }
        }
    }
}
