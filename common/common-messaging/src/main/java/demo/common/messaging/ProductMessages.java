package demo.common.messaging;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ProductMessages {
    private ProductMessages() {}

    public record CatalogInterpretation(UUID productId, UUID observationId, UUID catalogEntryId, Instant changedAt) {}

    public record IntegrationCreation(UUID productId, UUID observationId, long revision, UUID catalogEntryId,
                                      String marketCode, String marketProductCode, String tradeType, BigDecimal price,
                                      Instant observedAt, Instant integratedAt, Instant validUntil) {}

    public record ApprovalRequest(UUID integrationId, UUID observationId, long revision, boolean cancellation) {}

    public record ApprovalResponse(UUID integrationId, String status, boolean cancellation, List<String> failures) {
        public ApprovalResponse {
            failures = List.copyOf(failures);
        }
    }

    public record ProfitCalculationRequest(UUID profitId, UUID memberId, UUID buyingProductId,
                                           UUID buyingObservationId, UUID sellingProductId,
                                           UUID sellingObservationId, BigDecimal buyingPrice,
                                           BigDecimal sellingPrice, int gradeLevel) {
        public ProfitCalculationRequest {
            if (gradeLevel < 0 || gradeLevel > 2) {
                throw new IllegalArgumentException("지원하지 않는 회원 등급입니다.");
            }
        }
    }

    public record ProfitCalculationResponse(UUID profitId, UUID memberId, BigDecimal profit, List<String> failures) {
        public ProfitCalculationResponse {
            failures = List.copyOf(failures);
        }
    }
}
