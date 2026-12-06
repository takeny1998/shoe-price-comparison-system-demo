package demo.member.application.ports.input;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.member.domain.Notification.Status;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationQueryHandler {
    Optional<NotificationResult> findNotification(MemberId memberId, UUID profitId);

    record NotificationResult(Status status, Optional<Money> profit, List<String> failures) {
        public NotificationResult {
            failures = List.copyOf(failures);
        }
    }
}
