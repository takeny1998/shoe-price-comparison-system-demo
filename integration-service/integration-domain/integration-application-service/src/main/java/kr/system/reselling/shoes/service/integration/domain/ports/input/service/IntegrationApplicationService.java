package kr.system.reselling.shoes.service.integration.domain.ports.input.service;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public interface IntegrationApplicationService {

    @NonNull CreateResult createIntegration(@NotNull @Valid @NonNull CreateCommand command);

    @NonNull IntegrationFindResult findById(@NotNull @NonNull UUID integrationId);

    @NonNull IntegrationTrackingResult findByTrackingId(@NotNull @NonNull UUID trackingId);

    @Builder
    record CreateCommand(
            @NotNull @NonNull UUID observationId,
            @NotNull @NonNull Long revision,
            @NotBlank @NonNull String marketCode,
            @NotBlank @NonNull String marketProductCode,
            @NotNull @NonNull TradeType tradeType,
            @NotNull @NonNull Instant validUntil,
            @NotNull @NonNull Instant observedAt,
            @NotNull @NonNull List<@NotNull @Valid Line> lines
    ) {
        public CreateCommand {
            lines = lines == null ? null : Collections.unmodifiableList(new ArrayList<>(lines));
        }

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
        public record Line(
                @NotNull @NonNull UUID articleId,
                @NotEmpty @NonNull List<@NotNull UUID> sizeIds,
                @Nullable BigDecimal sellingPrice,
                @Nullable BigDecimal buyingPrice
        ) {
            public Line {
                sizeIds = sizeIds == null ? null : Collections.unmodifiableList(new ArrayList<>(sizeIds));
            }
        }
    }

    @Builder
    record CreateResult(
            @NotNull @NonNull UUID integrationId,
            @NotNull @NonNull UUID trackingId,
            @NotNull @NonNull IntegrationStatus status,
            @NotNull @NonNull Instant createdAt
    ) { }

    record IntegrationTrackingResult(
            @NotNull @NonNull UUID trackingId,
            @NotNull @NonNull IntegrationFindResult integration
    ) { }

    record IntegrationFindResult(
            @NotNull @NonNull UUID integrationId,
            @NotNull @NonNull UUID observationId,
            @NotNull @NonNull IntegrationStatus status,
            @NotNull @NonNull Instant validUntil,
            @NotNull @NonNull Instant observedAt,
            @NotNull @NonNull Instant createdAt,
            @NotNull @NonNull List<Line> lines
    ) {

        public record Line(
                @NotNull @NonNull UUID integrationLineId,
                @NotNull @NonNull UUID articleId,
                @NotNull @NonNull UUID sizeId,
                @Nullable BigDecimal maxSellingPrice,
                @Nullable BigDecimal minBuyingPrice
        ) { }
    }

}
