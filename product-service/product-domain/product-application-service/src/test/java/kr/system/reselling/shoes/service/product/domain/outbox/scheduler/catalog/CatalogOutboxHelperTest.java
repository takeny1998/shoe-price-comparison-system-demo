package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.catalog;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.CatalogOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.ResolutionEventPayload;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CatalogOutboxRepository;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static kr.system.reselling.shoes.flow.product.FlowConstants.PRODUCT_REINTEGRATION_FLOW_NAME;

class CatalogOutboxHelperTest {

    private static final Instant NOW = Instant.parse("2026-10-14T01:02:03Z");
    private final CatalogOutboxRepository repository = mock(CatalogOutboxRepository.class);
    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
    private final CatalogOutboxHelper helper = new CatalogOutboxHelper(
            repository, objectMapper, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void serializesPayloadAndPersistsCatalogOutboxMessagesInOneBatch() {
        final ResolutionEventPayload payload = new ResolutionEventPayload(
                UUID.randomUUID(), UUID.randomUUID(), "ARTICLE", "Air Max", BrandCode.NIKE, NOW);
        final ResolutionEventPayload secondPayload = new ResolutionEventPayload(
                UUID.randomUUID(), UUID.randomUUID(), "SIZE", "US 9", null, NOW);

        helper.saveAll(List.of(payload, secondPayload));

        @SuppressWarnings("unchecked")
        final var captor = org.mockito.ArgumentCaptor.forClass((Class<List<CatalogOutboxMessage>>) (Class<?>) List.class);
        verify(repository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(2);
        final CatalogOutboxMessage saved = captor.getValue().getFirst();
        assertThat(saved.getId()).isEqualTo(payload.eventId());
        assertThat(saved.getFlowId()).isNotNull();
        assertThat(saved.getType()).isEqualTo(PRODUCT_REINTEGRATION_FLOW_NAME);
        assertThat(saved.getOutboxStatus()).isEqualTo(OutboxStatus.STARTED);
        assertThat(saved.getCreatedAt()).isEqualTo(NOW);
        assertThat(objectMapper.readValue(saved.getPayload(), ResolutionEventPayload.class)).isEqualTo(payload);
        assertThat(captor.getValue().get(1).getFlowId()).isNotEqualTo(saved.getFlowId());
        assertThat(objectMapper.readValue(captor.getValue().get(1).getPayload(), ResolutionEventPayload.class))
                .isEqualTo(secondPayload);
    }

    @Test
    void completedCallbackSetsStatusAndProcessedAt() {
        final CatalogOutboxMessage message = CatalogOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(UUID.randomUUID())
                .type(PRODUCT_REINTEGRATION_FLOW_NAME)
                .payload("{}")
                .outboxStatus(OutboxStatus.STARTED)
                .createdAt(NOW)
                .build();
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        helper.updateOutboxMessage(message, OutboxStatus.COMPLETED);

        assertThat(message.getOutboxStatus()).isEqualTo(OutboxStatus.COMPLETED);
        assertThat(message.getProcessedAt()).isEqualTo(NOW);
        assertThat(message.getPayload()).isEqualTo("{}");
        assertThat(message.getCreatedAt()).isEqualTo(NOW);
        verify(repository).save(message);
    }

    @Test
    void failedCallbackDoesNotSetProcessedAt() {
        final CatalogOutboxMessage message = CatalogOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(UUID.randomUUID())
                .type(PRODUCT_REINTEGRATION_FLOW_NAME)
                .payload("{}")
                .outboxStatus(OutboxStatus.STARTED)
                .createdAt(NOW)
                .build();
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        helper.updateOutboxMessage(message, OutboxStatus.FAILED);

        assertThat(message.getOutboxStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(message.getProcessedAt()).isNull();
        verify(repository).save(message);
    }
}
