package demo.member.application.ports.input.message.listener;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import org.jspecify.annotations.Nullable;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import java.util.List;
import java.util.UUID;
import lombok.Builder;

public interface NotificationMessageListener {
    void createNotification(CreationRequest request);

    void onProfitCalculationCompleted(ProfitCalculationResponse response);

    void onProfitCalculationFailed(ProfitCalculationResponse response);

    @Builder
    record CreationRequest(UUID flowId, UUID profitId, MemberId memberId,
                                       ProductId buyingProductId, ObservationId buyingObservationId,
                                       ProductId sellingProductId, ObservationId sellingObservationId,
                                       Money buyingPrice, Money sellingPrice) {}

    @Builder
    record ProfitCalculationResponse(UUID sagaId, UUID profitId, MemberId memberId, @NotNull ProfitCalculationStatus status, @Nullable Money profit,
                                     List<@NotBlank String> failures) {
        public ProfitCalculationResponse {
            failures = List.copyOf(failures);
        }

        @AssertTrue(message = "견적 응답 상태와 금액·실패 사유가 일치해야 합니다.")
        public boolean isValidResult() {
            return switch (status) {
                case COMPLETED -> profit != null && failures.isEmpty();
                case FAILED -> profit == null && !failures.isEmpty();
                case PENDING -> false;
                case null -> true; // 상태 누락은 @NotNull에서 처리한다.
            };
        }
    }
}
