package demo.member.messaging;

import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationResponse;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;
import demo.member.messaging.exception.MemberMessagingException;
import demo.member.messaging.listener.memory.ProfitCalculationResponseMemoryListener;
import demo.member.messaging.mapper.ProductProfitCalculationMessagingDataMapper;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

final class ProfitCalculationResponseMemoryListenerTest {
    @Test
    void rejectsUnknownWireStatusBeforeDispatchAndPreservesFailureReasons() {
        final NotificationMessageListener input = mock(NotificationMessageListener.class);
        final ProfitCalculationResponseMemoryListener listener = new ProfitCalculationResponseMemoryListener(input, new ProductProfitCalculationMessagingDataMapper());
        final UUID flow = UUID.randomUUID();
        final UUID saga = UUID.randomUUID();
        final UUID profit = UUID.randomUUID();
        final UUID member = UUID.randomUUID();
        final List<String> failures = List.of("관측 없음");

        assertThrows(MemberMessagingException.class, () -> listener.receive(new MessageEnvelope<>(
                UUID.randomUUID(), flow, saga, new ProfitCalculationResponse(profit, member, "UNKNOWN", null, failures))));
        assertThrows(MemberMessagingException.class, () -> listener.receive(new MessageEnvelope<>(
                UUID.randomUUID(), flow, saga, new ProfitCalculationResponse(profit, member, "PENDING", null, failures))));
        verifyNoInteractions(input);

        listener.receive(new MessageEnvelope<>(
                UUID.randomUUID(), flow, saga, new ProfitCalculationResponse(profit, member, "FAILED", null, failures)));

        final ArgumentCaptor<NotificationMessageListener.ProfitCalculationResponse> response =
                ArgumentCaptor.forClass(NotificationMessageListener.ProfitCalculationResponse.class);
        verify(input).onProfitCalculationFailed(response.capture());
        assertEquals(saga, response.getValue().sagaId());
        assertEquals(ProfitCalculationStatus.FAILED, response.getValue().status());
        assertEquals(failures, response.getValue().failures());
    }
}
