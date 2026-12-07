package demo.common.messaging;

import org.jspecify.annotations.Nullable;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OpportunityMessages {

    @Builder
    public record ContributionRequest(UUID integrationId, UUID productId, UUID observationId, long revision,
            String marketCode, String marketProductCode, UUID entryId, @Nullable BigDecimal sellingPrice, @Nullable BigDecimal buyingPrice,
            Instant authorityAt, Instant integratedAt, Instant validUntil) {}

    public record ContributionCommand(UUID integrationId, ContributionAction action, Optional<ContributionRequest> contribution) {
        public static ContributionCommand pending(final ContributionRequest request) {
            return new ContributionCommand(request.integrationId(), ContributionAction.PENDING, Optional.of(request));
        }

        public static ContributionCommand cancelling(final UUID integrationId) {
            return new ContributionCommand(integrationId, ContributionAction.CANCELLING, Optional.empty());
        }
    }

    public enum ContributionAction { PENDING, CANCELLING }

    @Builder
    public record ContributionResponse(UUID integrationId, UUID contributionId, String status, List<String> failures) {
        public ContributionResponse {
            failures = List.copyOf(failures);
        }
    }

    @Builder
    public record ReleaseRequest(UUID integrationId) {}

    @Builder
    public record ProfitNotice(UUID profitId, UUID entryId, UUID buyingProductId, UUID buyingObservationId,
                               UUID sellingProductId, UUID sellingObservationId,
                               BigDecimal buyingPrice, BigDecimal sellingPrice) {}
}
