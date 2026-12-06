package demo.common.messaging;

import demo.common.domain.exception.DomainException;
import demo.common.messaging.MemoryMessageBus.FailureKind;
import demo.common.messaging.exception.MessageContractException;
import demo.common.messaging.exception.RetryableMessageHandlingException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MemoryMessageBusTest {
    @Test
    void retainsRejectionsAndOnlyRetriesExplicitTransientFailureWithItsOriginalMessageId() {
        final MemoryMessageBus bus = new MemoryMessageBus();
        final RuntimeException underlyingFailure = new IllegalStateException("합성 전송 장애");
        final List<UUID> handled = new ArrayList<>();
        final List<UUID> attempts = new ArrayList<>();
        bus.subscribe(String.class, message -> {
            switch (message.payload()) {
                case "계약 위반" -> throw new MessageContractException("잘못된 전송 자료");
                case "도메인 거절" -> throw new DomainException("허용되지 않는 상태") {};
                case "미분류 오류" -> throw underlyingFailure;
                case "일시 장애" -> {
                    if (attempts.isEmpty()) {
                        attempts.add(message.messageId());
                        throw new RetryableMessageHandlingException("재시도 가능한 장애", underlyingFailure);
                    }
                    handled.add(message.messageId());
                }
                default -> handled.add(message.messageId());
            }
        });
        bus.dispatch(envelope("계약 위반"));
        bus.dispatch(envelope("도메인 거절"));
        bus.dispatch(envelope("미분류 오류"));
        final MessageEnvelope<String> transientMessage = envelope("일시 장애");
        bus.dispatch(transientMessage);
        final MessageEnvelope<String> normalBusinessResponse = envelope("업무 실패 응답");
        bus.dispatch(normalBusinessResponse);
        assertEquals(List.of(FailureKind.INPUT_REJECTED, FailureKind.DOMAIN_REJECTED,
                        FailureKind.PROCESSING_ERROR, FailureKind.RETRYABLE),
                bus.failed().stream().map(MemoryMessageBus.FailedMessage::kind).toList());
        assertSame(underlyingFailure, bus.failed().getLast().cause().getCause());
        bus.retryFailed();
        assertTrue(bus.dispatchNext());
        assertFalse(bus.dispatchNext());
        assertEquals(List.of(normalBusinessResponse.messageId(), transientMessage.messageId()), handled);
        assertEquals(3, bus.failed().size());
    }

    private MessageEnvelope<String> envelope(final String payload) {
        return new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), null, payload);
    }
}
