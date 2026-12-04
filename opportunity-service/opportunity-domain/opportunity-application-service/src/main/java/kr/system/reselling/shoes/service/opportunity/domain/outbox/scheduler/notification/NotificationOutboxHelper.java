package kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.notification;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.exception.OpportunityApplicationException;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification.NotificationOutboxMessage;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification.NotificationEventPayload;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.NotificationOutboxRepository;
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
public class NotificationOutboxHelper {

    private final NotificationOutboxRepository repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional
    public void saveOutboxMessage(final @NonNull UUID profitId, final @NonNull NotificationEventPayload payload) {
        final NotificationOutboxMessage message = NotificationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(profitId)
                .createdAt(payload.createdAt())
                .type(PROFITABILITY_NOTIFICATION_FLOW_NAME)
                .payload(createPayload(payload))
                .outboxStatus(OutboxStatus.STARTED)
                .build();
        repository.save(message);
    }

    @Transactional(readOnly = true)
    public Optional<List<NotificationOutboxMessage>> findByTypeAndOutboxStatus(
            final @NonNull String type, final @NonNull OutboxStatus status) {
        return repository.findByTypeAndOutboxStatus(type, status);
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull NotificationOutboxMessage message,
                                    final @NonNull OutboxStatus status) {
        message.setOutboxStatus(status);
        if (status == OutboxStatus.COMPLETED) {
            message.setProcessedAt(clock.instant());
        }
        repository.save(message);
    }

    @Transactional
    public void deleteByTypeAndOutboxStatus(final @NonNull String type, final @NonNull OutboxStatus status) {
        repository.deleteByTypeAndOutboxStatus(type, status);
    }

    private String createPayload(final @NonNull NotificationEventPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException exception) {
            throw new OpportunityApplicationException("NotificationEventPayload 직렬화에 실패했습니다.", exception);
        }
    }
}
