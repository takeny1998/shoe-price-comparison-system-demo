package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.delivery;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.outbox.model.delivery.DeliveryOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.outbox.model.delivery.DiscordDeliveryPayload;
import kr.system.reselling.shoes.service.member.domain.exception.MemberApplicationException;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.DeliveryOutboxRepository;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.flow.member.FlowConstants.PROFITABILITY_NOTIFICATION_FLOW_NAME;

@Component
@RequiredArgsConstructor
public class DeliveryOutboxHelper {
    private final DeliveryOutboxRepository repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional
    public @NonNull DeliveryOutboxMessage saveDiscordDelivery(final @NonNull DiscordDeliveryPayload payload) {
        return save(DeliveryOutboxMessage.builder()
                .id(UUID.randomUUID())
                .notificationId(payload.notificationId())
                .createdAt(payload.createdAt())
                .type(PROFITABILITY_NOTIFICATION_FLOW_NAME)
                .channel(NotificationChannel.DISCORD)
                .payload(createPayload(payload))
                .outboxStatus(OutboxStatus.STARTED)
                .build());
    }

    @Transactional
    public @NonNull DeliveryOutboxMessage save(final @NonNull DeliveryOutboxMessage message) {
        return repository.save(message);
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull DeliveryOutboxMessage message, final @NonNull OutboxStatus status) {
        message.setOutboxStatus(status);
        if (status == OutboxStatus.COMPLETED) message.setProcessedAt(clock.instant());
        save(message);
    }

    @Transactional(readOnly = true)
    public Optional<List<DeliveryOutboxMessage>> findByTypeAndChannelAndOutboxStatus(
            final @NonNull String type, final @NonNull NotificationChannel channel, final @NonNull OutboxStatus status) {
        return repository.findByTypeAndChannelAndOutboxStatus(type, channel, status);
    }

    @Transactional
    public void deleteByTypeAndChannelAndOutboxStatus(
            final @NonNull String type, final @NonNull NotificationChannel channel, final @NonNull OutboxStatus status) {
        repository.deleteByTypeAndChannelAndOutboxStatus(type, channel, status);
    }

    private @NonNull String createPayload(final @NonNull DiscordDeliveryPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException exception) {
            throw new MemberApplicationException("DiscordDeliveryPayload 직렬화에 실패했습니다.", exception);
        }
    }
}
