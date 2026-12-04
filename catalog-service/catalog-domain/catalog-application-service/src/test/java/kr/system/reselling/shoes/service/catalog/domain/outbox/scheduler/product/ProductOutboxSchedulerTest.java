package kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.message.publisher.ProductReintegrationRequestPublisher;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class ProductOutboxSchedulerTest {

    private final ProductOutboxHelper helper = mock(ProductOutboxHelper.class);
    private final ProductReintegrationRequestPublisher publisher =
            mock(ProductReintegrationRequestPublisher.class);
    private final ProductOutboxScheduler scheduler =
            new ProductOutboxScheduler(helper, publisher);

    @Test
    void publishesStartedMessagesAndDoesNotQueryOtherStatuses() {
        final ProductOutboxMessage started = message(UUID.randomUUID(), OutboxStatus.STARTED);
        when(helper.findAllByStatus(OutboxStatus.STARTED))
                .thenReturn(Optional.of(List.of(started)));
        doAnswer(invocation -> {
            final ProductOutboxMessage message = invocation.getArgument(0);
            final BiConsumer<ProductOutboxMessage, OutboxStatus> callback =
                    invocation.getArgument(1);
            callback.accept(message, OutboxStatus.COMPLETED);
            return null;
        }).when(publisher).publish(any(ProductOutboxMessage.class), any());

        scheduler.processOutboxMessage();

        verify(helper).findAllByStatus(OutboxStatus.STARTED);
        verify(helper, never()).findAllByStatus(OutboxStatus.FAILED);
        verify(publisher).publish(any(ProductOutboxMessage.class), any());
        verify(helper).updateOutboxMessage(started, OutboxStatus.COMPLETED);
        verify(helper, never()).findAllByStatus(OutboxStatus.COMPLETED);
        verifyNoMoreInteractions(publisher);
    }

    private static ProductOutboxMessage message(
            final UUID eventId,
            final OutboxStatus status) {
        return ProductOutboxMessage.builder()
                .id(eventId)
                .flowId(UUID.randomUUID())
                .type(kr.system.reselling.shoes.flow.product.FlowConstants.PRODUCT_REINTEGRATION_FLOW_NAME)
                .resolutionId(UUID.randomUUID())
                .payload("{}")
                .outboxStatus(status)
                .build();
    }
}
