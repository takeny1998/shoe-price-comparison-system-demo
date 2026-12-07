package demo.member.application;

import demo.common.domain.valueobject.MemberId;
import demo.member.application.mapper.NotificationDataMapper;
import demo.member.application.ports.input.handler.query.NotificationQueryHandler;
import demo.member.application.ports.output.repository.NotificationRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class NotificationQueryService implements NotificationQueryHandler {
    private final NotificationRepository notifications;
    private final NotificationDataMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<NotificationResult> findNotification(final MemberId memberId, final UUID profitId) {
        return notifications.findNotification(memberId, profitId)
                .map(mapper::toNotificationResult);
    }
}
