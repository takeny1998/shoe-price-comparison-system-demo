package kr.system.reselling.shoes.service.opportunity.domain.ports.input.handler.query;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ProfitQueryHandler {

    List<ProfitFindResult> find(@NotNull @Valid @NonNull ProfitQuery query);

    @Builder
    record ProfitQuery(
            @Nullable BigDecimal minProfit,
            @Nullable BigDecimal maxProfit,
            @Nullable Instant createdAfter
    ) { }

    record ProfitFindResult(
            @NotNull @NonNull UUID profitId,
            @NotNull @NonNull UUID articleId,
            @NotNull @NonNull UUID sizeId,
            @NotNull @NonNull String sellingMarketCode,
            @NotNull @NonNull String sellingMarketProductCode,
            @NotNull @NonNull String buyingMarketCode,
            @NotNull @NonNull String buyingMarketProductCode,
            @NotNull @NonNull BigDecimal sellingPrice,
            @NotNull @NonNull BigDecimal buyingPrice,
            @NotNull @NonNull BigDecimal amount,
            @NotNull @NonNull Instant createdAt
    ) {
        @Builder
        public ProfitFindResult { }
    }

}
