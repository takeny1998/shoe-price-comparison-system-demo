package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.collection;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CollectionOutboxRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static kr.system.reselling.shoes.flow.collection.FlowConstants.COLLECTION_PRODUCT_CREATION_FLOW_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CollectionOutboxHelperTest {

    private static final Instant NOW = Instant.parse("2026-08-31T08:30:00Z");
    private final CollectionOutboxRepository repository = mock(CollectionOutboxRepository.class);
    private final ObjectMapper objectMapper = mock(ObjectMapper.class);
    private final CollectionOutboxHelper helper = new CollectionOutboxHelper(
            repository, objectMapper, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void savesResponseOutboxWithCollectionFlowIdentityAndPayload() throws Exception {
        final UUID flowId = UUID.randomUUID();
        final CollectionEventPayload payload = CollectionEventPayload.builder()
                .observationId(UUID.randomUUID())
                .observedAt(Instant.parse("2026-08-31T08:00:00Z"))
                .createdAt(Instant.parse("2026-08-31T08:00:01Z"))
                .build();
        when(objectMapper.writeValueAsString(payload)).thenReturn("serialized");
        when(repository.save(any(CollectionOutboxMessage.class))).thenAnswer(invocation -> invocation.getArgument(0));

        helper.saveResponseOutboxMessage(payload, OutboxStatus.STARTED, flowId);

        final ArgumentCaptor<CollectionOutboxMessage> captor = ArgumentCaptor.forClass(CollectionOutboxMessage.class);
        verify(repository).save(captor.capture());
        final CollectionOutboxMessage message = captor.getValue();
        assertThat(message.getId()).isNotNull();
        assertThat(message.getFlowId()).isEqualTo(flowId);
        assertThat(message.getCreatedAt()).isEqualTo(payload.createdAt());
        assertThat(message.getProcessedAt()).isEqualTo(NOW);
        assertThat(message.getType()).isEqualTo(COLLECTION_PRODUCT_CREATION_FLOW_NAME);
        assertThat(message.getPayload()).isEqualTo("serialized");
        assertThat(message.getOutboxStatus()).isEqualTo(OutboxStatus.STARTED);
    }

}
