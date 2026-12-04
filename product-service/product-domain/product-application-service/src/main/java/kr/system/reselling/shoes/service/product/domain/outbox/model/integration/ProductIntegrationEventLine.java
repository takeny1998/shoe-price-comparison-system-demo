package kr.system.reselling.shoes.service.product.domain.outbox.model.integration;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Builder
public record ProductIntegrationEventLine(
        @JsonProperty @NonNull UUID articleId,
        @JsonProperty @NonNull List<UUID> sizeIds,
        @JsonProperty @Nullable BigDecimal sellingPrice,
        @JsonProperty @Nullable BigDecimal buyingPrice
) {
    public ProductIntegrationEventLine {
        sizeIds = List.copyOf(sizeIds);
    }
}
