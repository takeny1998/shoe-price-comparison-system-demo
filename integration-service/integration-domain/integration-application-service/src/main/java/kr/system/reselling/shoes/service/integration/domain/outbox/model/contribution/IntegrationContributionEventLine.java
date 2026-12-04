package kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.UUID;

@Builder
public record IntegrationContributionEventLine(
        @JsonProperty @NonNull UUID articleId,
        @JsonProperty @NonNull UUID sizeId,
        @JsonProperty @Nullable BigDecimal sellingPrice,
        @JsonProperty @Nullable BigDecimal buyingPrice
) { }
