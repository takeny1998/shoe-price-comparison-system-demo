package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.IntegrationRequestMessagePublisher;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductApprovalResponseMessagePublisher;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import static kr.system.reselling.shoes.saga.integration.SagaConstants.INTEGRATION_SAGA_NAME;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class IntegrationOutboxSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-10-14T09:00:00Z");

    private final IntegrationOutboxHelper helper = mock(IntegrationOutboxHelper.class);
    private final IntegrationRequestMessagePublisher requestPublisher = mock(IntegrationRequestMessagePublisher.class);
    private final ProductApprovalResponseMessagePublisher approvalResponsePublisher =
            mock(ProductApprovalResponseMessagePublisher.class);
    private final IntegrationOutboxScheduler scheduler =
            new IntegrationOutboxScheduler(helper, requestPublisher, approvalResponsePublisher);

    @Test
    void publishesStartedApprovalResponseWithoutSagaStatusFilter() {
        final IntegrationOutboxMessage message = IntegrationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(UUID.randomUUID())
                .type(INTEGRATION_SAGA_NAME)
                .createdAt(NOW)
                .payload("{}")
                .outboxStatus(OutboxStatus.STARTED)
                .build();
        when(helper.getRequestOutboxMessageByOutboxStatus(OutboxStatus.STARTED)).thenReturn(Optional.empty());
        when(helper.getApprovalResponseOutboxMessageByOutboxStatus(OutboxStatus.STARTED))
                .thenReturn(Optional.of(List.of(message)));

        scheduler.processOutboxMessage();

        @SuppressWarnings("unchecked")
        final ArgumentCaptor<BiConsumer<IntegrationOutboxMessage, OutboxStatus>> callbackCaptor =
                ArgumentCaptor.forClass(BiConsumer.class);
        verify(approvalResponsePublisher).publish(eq(message), callbackCaptor.capture());
        callbackCaptor.getValue().accept(message, OutboxStatus.COMPLETED);
        verify(helper).updateOutboxMessage(message, OutboxStatus.COMPLETED);
        verifyNoInteractions(requestPublisher);
    }

    @Test
    void publishesStartedIntegrationRequest() {
        final IntegrationOutboxMessage message = IntegrationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(UUID.randomUUID())
                .type("ObservationIntegrationRequestFlow")
                .createdAt(NOW)
                .payload("{}")
                .outboxStatus(OutboxStatus.STARTED)
                .build();
        when(helper.getRequestOutboxMessageByOutboxStatus(OutboxStatus.STARTED))
                .thenReturn(Optional.of(List.of(message)));
        when(helper.getApprovalResponseOutboxMessageByOutboxStatus(OutboxStatus.STARTED))
                .thenReturn(Optional.empty());

        scheduler.processOutboxMessage();

        verify(helper).getRequestOutboxMessageByOutboxStatus(OutboxStatus.STARTED);
        verify(requestPublisher).publish(eq(message), any());
    }
}
