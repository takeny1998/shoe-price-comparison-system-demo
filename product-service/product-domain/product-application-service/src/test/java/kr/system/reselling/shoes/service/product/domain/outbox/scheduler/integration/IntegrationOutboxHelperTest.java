package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.ProductIntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.IntegrationOutboxRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static kr.system.reselling.shoes.flow.observation.FlowConstants.OBSERVATION_FLOW_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class IntegrationOutboxHelperTest {

    private static final Instant NOW = Instant.parse("2026-09-07T03:00:00Z");
    private final IntegrationOutboxRepository outboxRepository = mock(IntegrationOutboxRepository.class);
    private final ObjectMapper objectMapper = mock(ObjectMapper.class);
    private final IntegrationOutboxHelper helper = new IntegrationOutboxHelper(
            outboxRepository,
            objectMapper,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void persistsSuppliedRequestFlowId() throws Exception {
        final UUID flowId = UUID.randomUUID();
        final ProductIntegrationEventPayload payload = ProductIntegrationEventPayload.builder()
                .observationId(UUID.randomUUID())
                .tradeType(TradeType.BUYING)
                .marketCode("MUSINSA")
                .marketProductCode("M-1")
                .observedAt(NOW)
                .validUntil(NOW.plusSeconds(3600))
                .lines(List.of())
                .build();
        when(objectMapper.writeValueAsString(payload)).thenReturn("{}");
        when(outboxRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        helper.saveRequestOutboxMessage(payload, OutboxStatus.STARTED, flowId);

        final ArgumentCaptor<IntegrationOutboxMessage> captor =
                ArgumentCaptor.forClass(IntegrationOutboxMessage.class);
        verify(outboxRepository).save(captor.capture());

        final IntegrationOutboxMessage message = captor.getValue();
        assertThat(message.getFlowId()).isEqualTo(flowId);
        assertThat(message.getId()).isNotNull();
        assertThat(message.getOutboxStatus()).isEqualTo(OutboxStatus.STARTED);
        assertThat(message.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void serializesAndSavesRequestMessagesInOneBatch() throws Exception {
        final List<ProductIntegrationEventPayload> payloads = List.of(
                requestPayload(1), requestPayload(2), requestPayload(3));
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(outboxRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        helper.saveRequestOutboxMessages(payloads);

        final ArgumentCaptor<List<IntegrationOutboxMessage>> captor =
                ArgumentCaptor.forClass(List.class);
        verify(outboxRepository).saveAll(captor.capture());
        final List<IntegrationOutboxMessage> messages = captor.getValue();
        assertThat(messages).hasSize(3)
                .allSatisfy(message -> {
                    assertThat(message.getType()).isEqualTo(OBSERVATION_FLOW_NAME);
                    assertThat(message.getPayload()).isEqualTo("{}");
                    assertThat(message.getOutboxStatus()).isEqualTo(OutboxStatus.STARTED);
                    assertThat(message.getCreatedAt()).isEqualTo(NOW);
                });
        assertThat(messages).extracting(IntegrationOutboxMessage::getId)
                .doesNotContainNull().doesNotHaveDuplicates();
        assertThat(messages).extracting(IntegrationOutboxMessage::getFlowId)
                .doesNotContainNull().doesNotHaveDuplicates();
        verify(outboxRepository, never()).save(any());
    }

    @Test
    void savesApprovalResponseWithSuppliedSagaId() throws Exception {
        final UUID sagaId = UUID.randomUUID();
        final IntegrationEventPayload payload = IntegrationEventPayload.builder()
                .integrationId(UUID.randomUUID())
                .observationId(UUID.randomUUID())
                .integrationApprovalStatus(IntegrationApprovalStatus.APPROVED)
                .failureMessages(List.of())
                .createdAt(NOW)
                .build();
        when(objectMapper.writeValueAsString(payload)).thenReturn("{\"approved\":true}");
        when(outboxRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        helper.saveResponseOutboxMessage(
                payload,
                IntegrationApprovalStatus.APPROVED,
                OutboxStatus.COMPLETED,
                sagaId);

        final ArgumentCaptor<IntegrationOutboxMessage> captor =
                ArgumentCaptor.forClass(IntegrationOutboxMessage.class);
        verify(outboxRepository).save(captor.capture());
        assertThat(captor.getValue().getSagaId()).isEqualTo(sagaId);
    }

    private static ProductIntegrationEventPayload requestPayload(final long suffix) {
        return ProductIntegrationEventPayload.builder()
                .observationId(UUID.fromString("00000000-0000-0000-0000-%012d".formatted(suffix)))
                .tradeType(TradeType.BUYING)
                .marketCode("MUSINSA")
                .marketProductCode("M-1")
                .observedAt(NOW)
                .validUntil(NOW.plusSeconds(3600))
                .lines(List.of())
                .build();
    }
}
