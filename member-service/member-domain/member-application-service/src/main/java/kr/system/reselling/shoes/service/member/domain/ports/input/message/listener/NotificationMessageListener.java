package kr.system.reselling.shoes.service.member.domain.ports.input.message.listener;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificationMessageListener {

    void createNotification(@NotNull @Valid NotificationMessageListener.@NonNull CreationRequest candidate);

    void onProfitCalculationCompleted(@NotNull @Valid @NonNull ProfitCalculationResponse response);

    void onProfitCalculationFailed(@NotNull @Valid @NonNull ProfitCalculationResponse response);

    @Builder
    record CreationRequest(
            @NotNull @NonNull UUID memberId,
            @NotNull @NonNull NotificationChannel channel,
            @NotNull @NonNull UUID flowId,
            @NotNull @NonNull UUID profitId,
            @NotNull @NonNull String sellingMarketCode,
            @NotNull @NonNull String sellingMarketProductCode,
            @NotNull @NonNull String buyingMarketCode,
            @NotNull @NonNull String buyingMarketProductCode,
            @NotNull @NonNull UUID articleId,
            @NotNull @NonNull UUID sizeId
    ) { }

    record ProfitCalculationResponse(
            @NotNull @NonNull UUID sagaId,
            @Nullable UUID profitCalculationId,
            @NotNull @NonNull ProfitCalculationStatus profitCalculationStatus,
            @Nullable Money profit,
            @NotNull @NonNull List<@NotNull String> failureMessages) {

        @AssertTrue(message = "Profit calculation response state is invalid")
        public boolean isValidState() {
            if (sagaId == null
                    || profitCalculationStatus == null
                    || failureMessages == null) return false;
            return switch (profitCalculationStatus) {
                case COMPLETED -> profit != null
                        && failureMessages.isEmpty();
                case FAILED -> profit == null && !failureMessages.isEmpty();
                case PENDING -> false;
            };
        }
    }
}
