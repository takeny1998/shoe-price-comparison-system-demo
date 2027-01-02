package demo.market.application.outbox.scheduler.notification;

import demo.market.application.outbox.model.notification.NotificationOutboxMessage;
import demo.market.application.outbox.model.notification.ProfitFoundEventPayload;
import demo.market.application.ports.output.repository.NotificationOutboxRepository;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public class NotificationOutboxHelper {
    private final NotificationOutboxRepository repository;

    @Transactional(readOnly = true)
    public List<NotificationOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findByOutboxStatus(status);
    }

    /** 알림은 가격 교체의 답이 아니므로, 수익 번호로 새 흐름을 시작한다. */
    @Transactional
    public void saveNotificationOutboxMessage(final ProfitFoundEventPayload payload, final Instant createdAt) {
        repository.save(
                NotificationOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(payload.profitId())
                        .createdAt(createdAt)
                        .payload(OutboxJson.write(payload))
                        .outboxStatus(OutboxStatus.STARTED)
                        .build());
    }

    @Transactional
    public void updateOutboxStatus(final NotificationOutboxMessage message, final OutboxStatus status) {
        repository.updateStatus(message.messageId(), status);
    }
}
