package demo.product.domain.event;

import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import java.util.List;
import java.util.Optional;
import lombok.Builder;

@Builder
public record ProfitCalculationEvent(Optional<Money> profit, List<String> failureMessages) {
    public ProfitCalculationEvent {
        failureMessages = List.copyOf(failureMessages);
    }

    public ProfitCalculationStatus status() {
        return failureMessages.isEmpty() ? ProfitCalculationStatus.COMPLETED : ProfitCalculationStatus.FAILED;
    }
}
