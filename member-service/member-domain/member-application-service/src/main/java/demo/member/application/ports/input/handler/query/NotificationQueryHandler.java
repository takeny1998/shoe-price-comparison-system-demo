package demo.member.application.ports.input.handler.query;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.member.domain.valueobject.NotificationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationQueryHandler {
    Optional<NotificationResult> findNotification(MemberId memberId, UUID profitId);

    record NotificationResult(NotificationStatus status, Optional<Money> profit, List<String> failures) {
        public NotificationResult {
            failures = List.copyOf(failures);
        }
    }
}
