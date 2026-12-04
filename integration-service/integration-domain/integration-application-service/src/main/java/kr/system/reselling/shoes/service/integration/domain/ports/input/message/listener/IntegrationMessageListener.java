package kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface IntegrationMessageListener {

    void createIntegration(@Valid @NonNull CreationRequest creationRequest);

    @Builder
    record CreationRequest(
            @NotNull @NonNull UUID flowId,
            @NotNull @NonNull UUID observationId,
            @NotNull @NonNull Long revision,
            @NotBlank @NonNull String marketCode,
            @NotBlank @NonNull String marketProductCode,
            @NotNull @NonNull TradeType tradeType,
            @NotNull @NonNull Instant validUntil,
            @NotNull @NonNull Instant observedAt,
            @NotNull @NonNull List<@NotNull @Valid Line> lines
    ) {
        @AssertTrue(message = "line prices must match the integration trade type")
        public boolean hasPricesForTradeType() {
            if (tradeType == null || lines == null) {
                return true;
            }
            return lines.stream().allMatch(line -> line == null
                    || (tradeType == TradeType.BUYING
                            ? line.sellingPrice() == null
                            : line.buyingPrice() == null));
        }

        @Builder
        public record Line(@NotNull @NonNull UUID articleId,
                           @NotEmpty @NonNull List<@NotNull UUID> sizeIds,
                           @Nullable BigDecimal sellingPrice,
                           @Nullable BigDecimal buyingPrice) {
        }
    }

    void onContributionCompleted(@Valid @NonNull ContributionResponse response);

    void onContributionFailed(@Valid @NonNull ContributionResponse response);

    void onContributionCancelled(@Valid @NonNull ContributionResponse response);

    void onIntegrationApproved(@Valid IntegrationMessageListener.@NonNull ApprovalResponse response);

    void onIntegrationCancelled(@Valid IntegrationMessageListener.@NonNull ApprovalResponse response);

    void onIntegrationFailed(@Valid IntegrationMessageListener.@NonNull ApprovalResponse response);

    @Builder
    record ContributionResponse(@NotNull @NonNull UUID sagaId,
                                @NotNull @NonNull UUID integrationId,
                                @NotNull @NonNull UUID contributionId,
                                @NotNull @NonNull ContributionStatus contributionStatus,
                                @NonNull List<String> failureMessages,
                                @NotNull @NonNull Instant createdAt) {
        public ContributionResponse(
                final @NotNull @NonNull UUID sagaId,
                final @NotNull @NonNull UUID integrationId,
                final @NotNull @NonNull UUID contributionId,
                final @NotNull @NonNull ContributionStatus contributionStatus,
                final @NonNull List<String> failureMessages,
                final @NotNull @NonNull Instant createdAt) {
            this.sagaId = sagaId;
            this.integrationId = integrationId;
            this.contributionId = contributionId;
            this.contributionStatus = contributionStatus;
            this.failureMessages = List.copyOf(failureMessages);
            this.createdAt = createdAt;
        }
    }

    @Builder
    record ApprovalResponse(@NotNull @NonNull UUID sagaId,
                            @NotNull @NonNull UUID observationId,
                            @NotNull @NonNull UUID integrationId,
                            @NotNull @NonNull IntegrationApprovalStatus acceptanceStatus,
                            @NonNull List<String> failureMessages,
                            @NotNull @NonNull Instant createdAt) {
        public ApprovalResponse(
                final @NotNull @NonNull UUID sagaId,
                final @NotNull @NonNull UUID observationId,
                final @NotNull @NonNull UUID integrationId,
                final @NotNull @NonNull IntegrationApprovalStatus acceptanceStatus,
                final @NonNull List<String> failureMessages,
                final @NotNull @NonNull Instant createdAt) {
            this.sagaId = sagaId;
            this.observationId = observationId;
            this.integrationId = integrationId;
            this.acceptanceStatus = acceptanceStatus;
            this.failureMessages = List.copyOf(failureMessages);
            this.createdAt = createdAt;
        }
    }
}
