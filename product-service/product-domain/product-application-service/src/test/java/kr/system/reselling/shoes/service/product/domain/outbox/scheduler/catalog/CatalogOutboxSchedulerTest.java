package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.catalog;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.CatalogOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ResolutionCreatedMessagePublisher;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static kr.system.reselling.shoes.flow.product.FlowConstants.PRODUCT_REINTEGRATION_FLOW_NAME;

class CatalogOutboxSchedulerTest {

    private final CatalogOutboxHelper helper = mock(CatalogOutboxHelper.class);
    private final ResolutionCreatedMessagePublisher publisher =
            mock(ResolutionCreatedMessagePublisher.class);
    private final CatalogOutboxScheduler scheduler =
            new CatalogOutboxScheduler(helper, publisher);

    @Test
    void publishesEachStartedOutboxAndAppliesSuccessfulCallback() {
        final CatalogOutboxMessage first = message(OutboxStatus.STARTED);
        final CatalogOutboxMessage second = message(OutboxStatus.STARTED);
        when(helper.findAllByStatus(OutboxStatus.STARTED))
                .thenReturn(Optional.of(List.of(first, second)));
        doAnswer(invocation -> {
            final CatalogOutboxMessage message = invocation.getArgument(0);
            message.setOutboxStatus(invocation.getArgument(1));
            return null;
        }).when(helper).updateOutboxMessage(
                any(CatalogOutboxMessage.class),
                any(OutboxStatus.class));
        doAnswer(invocation -> {
            final CatalogOutboxMessage message = invocation.getArgument(0);
            final BiConsumer<CatalogOutboxMessage, OutboxStatus> callback =
                    invocation.getArgument(1);
            callback.accept(message, OutboxStatus.COMPLETED);
            return null;
        }).when(publisher).publish(any(CatalogOutboxMessage.class), any());

        scheduler.processOutboxMessage();

        assertThat(first.getOutboxStatus()).isEqualTo(OutboxStatus.COMPLETED);
        assertThat(second.getOutboxStatus()).isEqualTo(OutboxStatus.COMPLETED);
        verify(helper).findAllByStatus(OutboxStatus.STARTED);
        verify(publisher).publish(eq(first), any());
        verify(publisher).publish(eq(second), any());
        verify(helper).updateOutboxMessage(first, OutboxStatus.COMPLETED);
        verify(helper).updateOutboxMessage(second, OutboxStatus.COMPLETED);
        verifyNoMoreInteractions(helper, publisher);
    }

    private static CatalogOutboxMessage message(final OutboxStatus status) {
        return CatalogOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(UUID.randomUUID())
                .type(PRODUCT_REINTEGRATION_FLOW_NAME)
                .payload("{}")
                .outboxStatus(status)
                .build();
    }
}
