package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.catalog;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.exception.ProductApplicationException;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.CatalogOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.ResolutionEventPayload;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CatalogOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.flow.product.FlowConstants.PRODUCT_REINTEGRATION_FLOW_NAME;

@Component
@RequiredArgsConstructor
public class CatalogOutboxHelper {

    private final CatalogOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional
    public void saveAll(final @NonNull List<ResolutionEventPayload> payloads) {
        final List<CatalogOutboxMessage> messages = payloads.stream()
                .map(payload -> CatalogOutboxMessage.builder()
                        .id(payload.eventId())
                        .flowId(UUID.randomUUID())
                        .type(PRODUCT_REINTEGRATION_FLOW_NAME)
                        .payload(createPayload(payload))
                        .outboxStatus(OutboxStatus.STARTED)
                        .createdAt(clock.instant())
                        .build())
                .toList();
        outboxRepository.saveAll(messages);
    }

    @Transactional
    public CatalogOutboxMessage save(final @NonNull CatalogOutboxMessage message) {
        return outboxRepository.save(message);
    }

    @Transactional
    public void updateOutboxMessage(
            final @NonNull CatalogOutboxMessage message,
            final @NonNull OutboxStatus status) {
        message.setOutboxStatus(status);
        message.setProcessedAt(status == OutboxStatus.COMPLETED ? clock.instant() : null);
        save(message);
    }

    @Transactional(readOnly = true)
    public Optional<List<CatalogOutboxMessage>> findAllByStatus(final @NonNull OutboxStatus status) {
        return outboxRepository.findAllByStatus(status);
    }

    @Transactional
    public void deleteByStatus(final @NonNull OutboxStatus status) {
        outboxRepository.deleteByStatus(status);
    }

    private String createPayload(final @NonNull ResolutionEventPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException exception) {
            throw new ProductApplicationException("Resolution 생성 Payload 직렬화에 실패했습니다.", exception);
        }
    }

}
