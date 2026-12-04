package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.collection;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.exception.ProductApplicationException;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CollectionOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.flow.collection.FlowConstants.COLLECTION_PRODUCT_CREATION_FLOW_NAME;

@Component
@RequiredArgsConstructor
public class CollectionOutboxHelper {

    private final CollectionOutboxRepository outboxRepository;

    private final ObjectMapper objectMapper;

    private final Clock clock;

    @Transactional
    public void saveResponseOutboxMessage(final @NonNull CollectionEventPayload payload,
                                          final @NonNull OutboxStatus outboxStatus,
                                          final @NonNull UUID flowId) {
        save(CollectionOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(flowId)
                .createdAt(payload.createdAt())
                .processedAt(clock.instant())
                .type(COLLECTION_PRODUCT_CREATION_FLOW_NAME)
                .payload(createPayload(payload))
                .outboxStatus(outboxStatus)
                .build());
    }

    @Transactional
    public @NonNull CollectionOutboxMessage save(final @NonNull CollectionOutboxMessage message) {
        return outboxRepository.save(message);
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull CollectionOutboxMessage message, final @NonNull OutboxStatus outboxStatus) {
        message.setOutboxStatus(outboxStatus);
        save(message);
    }

    @Transactional(readOnly = true)
    public Optional<List<CollectionOutboxMessage>> getCollectionMessageByOutboxStatus(@NonNull OutboxStatus outboxStatus) {
        return outboxRepository.findByTypeAndOutboxStatus(COLLECTION_PRODUCT_CREATION_FLOW_NAME, outboxStatus);
    }

    @Transactional(readOnly = true)
    public @NonNull Optional<CollectionOutboxMessage> getCompletedCollectionMessageByFlowIdAndOutboxStatus(final @NonNull UUID flowId, @NonNull OutboxStatus outboxStatus) {
        return outboxRepository.findByTypeAndFlowIdAndOutboxStatus(COLLECTION_PRODUCT_CREATION_FLOW_NAME, flowId, outboxStatus);
    }

    @Transactional
    public void deleteCollectionMessageByOutboxStatus(final @NonNull OutboxStatus outboxStatus) {
        outboxRepository.deleteByTypeAndOutboxStatus(COLLECTION_PRODUCT_CREATION_FLOW_NAME, outboxStatus);
    }

    private @NonNull String createPayload(final @NonNull Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException e) {
            throw new ProductApplicationException("EventPayload 직렬화에 실패했습니다.", e);
        }
    }
}
