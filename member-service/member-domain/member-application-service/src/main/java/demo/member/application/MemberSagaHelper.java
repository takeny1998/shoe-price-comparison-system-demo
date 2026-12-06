package demo.member.application;

import demo.member.domain.valueobject.NotificationStatus;
import demo.saga.SagaStatus;

public final class MemberSagaHelper {
    public SagaStatus notificationStatusToSagaStatus(final NotificationStatus status) {
        return switch (status) {
            case PENDING -> SagaStatus.STARTED;
            case CALCULATED, SATISFIED -> SagaStatus.SUCCEEDED;
            case FAILED -> SagaStatus.FAILED;
        };
    }
}
