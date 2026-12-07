package demo.product.application.outbox.model.member;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record MemberOutboxMessage(UUID messageId, UUID flowId, UUID sagaId, String type, ProfitResponse payload) {
    public static final String MEMBER_PROFIT_CALCULATION_SAGA_NAME = "MemberProfitCalculationSaga";

    @Builder
    public record ProfitResponse(UUID flowId, UUID sagaId, UUID profitId, MemberId memberId,
                          ProfitCalculationStatus status, Optional<Money> profit, List<String> failures) {
        public ProfitResponse {
            failures = List.copyOf(failures);
        }
    }
}
