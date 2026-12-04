package kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification;

import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Builder
public record NotificationEventProfit(
        @JsonProperty @NonNull UUID profitId,
        @JsonProperty @NonNull String sellingMarketCode,
        @JsonProperty @NonNull String sellingMarketProductCode,
        @JsonProperty @NonNull String buyingMarketCode,
        @JsonProperty @NonNull String buyingMarketProductCode,
        @JsonProperty @JsonAlias("sellingProductId") @NonNull UUID sellingObservationId,
        @JsonProperty @JsonAlias("buyingProductId") @NonNull UUID buyingObservationId,
        @JsonProperty @NonNull BigDecimal sellingPrice,
        @JsonProperty @NonNull BigDecimal buyingPrice,
        @JsonProperty @NonNull BigDecimal amount,
        @JsonProperty @NonNull Instant createdAt
) { }
