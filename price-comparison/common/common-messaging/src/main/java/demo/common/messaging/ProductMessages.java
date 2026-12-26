package demo.common.messaging;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ProductMessages {


    @Builder
    public record IntegrationCreation(UUID productId, UUID observationId, long revision, UUID catalogEntryId,
                                      String marketCode, String marketProductCode, String tradeType, BigDecimal price,
                                      Instant observedAt, Instant integratedAt, Instant validUntil) {}

    @Builder
    public record ApprovalRequest(UUID integrationId, UUID observationId, long revision, boolean cancellation) {}

    @Builder
    public record ApprovalResponse(UUID integrationId, String status, boolean cancellation, List<String> failures) {
        public ApprovalResponse {
            failures = List.copyOf(failures);
        }
    }

}
