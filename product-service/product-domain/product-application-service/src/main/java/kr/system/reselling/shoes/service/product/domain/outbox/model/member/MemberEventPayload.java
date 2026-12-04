package kr.system.reselling.shoes.service.product.domain.outbox.model.member;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Builder
public record MemberEventPayload(
        @JsonProperty @NonNull UUID sagaId,
        @JsonProperty @NonNull UUID profitCalculationId,
        @JsonProperty @NonNull ProfitCalculationStatus profitCalculationStatus,
        @JsonProperty @Nullable BigDecimal profit,
        @JsonProperty @NonNull List<String> failureMessages) {

    public MemberEventPayload {
        failureMessages = List.copyOf(failureMessages);
    }
}
