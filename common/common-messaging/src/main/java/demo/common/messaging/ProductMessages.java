package demo.common.messaging;

import demo.common.domain.valueobject.ProfitCalculationStatus;
import org.jspecify.annotations.Nullable;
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
    public record CatalogInterpretation(UUID productId, UUID observationId, UUID catalogEntryId, Instant changedAt) {}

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

    @Builder
    public record ProfitCalculationRequest(UUID profitId, UUID memberId, UUID buyingProductId,
                                           UUID buyingObservationId, UUID sellingProductId,
                                           UUID sellingObservationId, BigDecimal buyingPrice,
                                           BigDecimal sellingPrice, int gradeLevel) {}

    @Builder
    public record ProfitCalculationResponse(UUID profitId, UUID memberId, ProfitCalculationStatus status, @Nullable BigDecimal profit, List<String> failures) {
        public ProfitCalculationResponse {
            failures = List.copyOf(failures);
        }
    }
}
