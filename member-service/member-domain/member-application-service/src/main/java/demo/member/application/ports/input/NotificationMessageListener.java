package demo.member.application.ports.input;

import org.jspecify.annotations.Nullable;
import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import java.util.List;
import java.util.UUID;

public interface NotificationMessageListener {
    void createNotification(NotificationCreationRequest request);

    void onProfitCalculationCompleted(ProfitCalculationResponse response);

    void onProfitCalculationFailed(ProfitCalculationResponse response);

    record NotificationCreationRequest(UUID flowId, UUID profitId, MemberId memberId,
                                       ProductId buyingProductId, ObservationId buyingObservationId,
                                       ProductId sellingProductId, ObservationId sellingObservationId,
                                       Money buyingPrice, Money sellingPrice) {}

    record ProfitCalculationResponse(UUID sagaId, UUID profitId, MemberId memberId, @Nullable Money profit,
                                     List<String> failures) {
        public ProfitCalculationResponse {
            failures = List.copyOf(failures);
        }
    }
}
