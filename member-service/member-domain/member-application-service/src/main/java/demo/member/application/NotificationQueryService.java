package demo.member.application;

import demo.common.domain.MemberId;
import demo.member.application.ports.input.NotificationQueryHandler;
import demo.member.application.ports.output.NotificationRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationQueryService implements NotificationQueryHandler {
    private final NotificationRepository notifications;

    @Override
    public Optional<NotificationResult> findNotification(final MemberId memberId, final UUID profitId) {
        return notifications.findNotification(memberId, profitId)
                .map(notification -> new NotificationResult(notification.status(), notification.profit(), notification.failures()));
    }
}
