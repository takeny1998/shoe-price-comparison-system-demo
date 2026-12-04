package kr.system.reselling.shoes.service.member.domain.outbox.model.product;

import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import kr.system.reselling.shoes.domain.valueobject.Condition;

import java.util.UUID;

public record ProfitCalculationRequest(
        @JsonProperty @NonNull String buyingMarketCode,
        @JsonProperty @NonNull String buyingMarketProductCode,
        @JsonProperty @NonNull String sellingMarketCode,
        @JsonProperty @NonNull String sellingMarketProductCode,
        @JsonProperty @NonNull UUID articleId,
        @JsonProperty @NonNull UUID sizeId,
        @JsonProperty @NonNull Condition condition) {
}
