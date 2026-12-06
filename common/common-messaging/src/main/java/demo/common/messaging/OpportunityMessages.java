package demo.common.messaging;

import org.jspecify.annotations.Nullable;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OpportunityMessages {

    public record ContributionRequest(UUID integrationId, UUID productId, UUID observationId, long revision,
            String marketCode, String marketProductCode, UUID entryId, @Nullable BigDecimal sellingPrice, @Nullable BigDecimal buyingPrice,
            Instant authorityAt, Instant integratedAt, Instant validUntil) {}

    public record CancellationRequest(UUID integrationId) {}

    public record ContributionResponse(UUID integrationId, UUID contributionId, String status, List<String> failures) {
        public ContributionResponse {
            failures = List.copyOf(failures);
        }
    }

    public record ReleaseRequest(UUID integrationId) {}

    public record ProfitNotice(UUID profitId, UUID entryId, UUID buyingProductId, UUID buyingObservationId,
                               UUID sellingProductId, UUID sellingObservationId,
                               BigDecimal buyingPrice, BigDecimal sellingPrice) {}
}
