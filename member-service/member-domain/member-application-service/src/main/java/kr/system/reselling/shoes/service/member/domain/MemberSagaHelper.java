package kr.system.reselling.shoes.service.member.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationStatus;
import org.springframework.stereotype.Component;

@Component
public class MemberSagaHelper {

    public @NonNull SagaStatus notificationStatusToSagaStatus(final @NonNull NotificationStatus status) {
        return switch (status) {
            case PENDING -> SagaStatus.STARTED;
            case CALCULATED, SATISFIED -> SagaStatus.SUCCEEDED;
            case FAILED -> SagaStatus.FAILED;
        };
    }
}
