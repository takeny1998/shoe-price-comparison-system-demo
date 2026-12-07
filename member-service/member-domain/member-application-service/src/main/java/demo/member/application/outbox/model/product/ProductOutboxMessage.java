package demo.member.application.outbox.model.product;

import demo.saga.SagaStatus;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ProductOutboxMessage(UUID messageId, UUID sagaId, ProductEventPayload payload, SagaStatus sagaStatus) {
    public static final String MEMBER_PROFIT_CALCULATION_SAGA_NAME = "MemberProfitCalculationSaga";

    public String type() {
        return MEMBER_PROFIT_CALCULATION_SAGA_NAME;
    }
}
