package kr.system.reselling.shoes.service.product.domain.outbox.model.integration;

import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Builder
public record ProductIntegrationEventPayload(
        @JsonProperty @JsonAlias("productId") @NonNull UUID observationId,
        @JsonProperty @NonNull String marketCode,
        @JsonProperty @NonNull String marketProductCode,
        @JsonProperty @NonNull TradeType tradeType,
        @JsonProperty long revision,
        @JsonProperty @NonNull Instant observedAt,
        @JsonProperty @NonNull Instant validUntil,
        @JsonProperty @NonNull List<ProductIntegrationEventLine> lines
) { }
