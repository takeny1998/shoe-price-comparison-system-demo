package kr.system.reselling.shoes.service.product.domain.ports.input.message.listener;

import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import kr.system.reselling.shoes.domain.valueobject.Condition;

import java.util.UUID;

public record ProfitCalculationRequest(
        @NotNull @NonNull UUID sagaId,
        @NotBlank @NonNull String buyingMarketCode,
        @NotBlank @NonNull String buyingMarketProductCode,
        @NotBlank @NonNull String sellingMarketCode,
        @NotBlank @NonNull String sellingMarketProductCode,
        @NotNull @NonNull UUID articleId,
        @NotNull @NonNull UUID sizeId,
        @Valid @NotNull @NonNull Condition condition) {
}
