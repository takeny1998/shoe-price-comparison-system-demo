package demo.common.messaging;

import static org.junit.jupiter.api.Assertions.*;

import demo.common.messaging.exception.MessageContractException;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

class MemoryMessageBusTest {
    @Test
    void preservesFailuresAndContinuesDispatch() {
        MemoryMessageBus bus = new MemoryMessageBus();
        ArrayList<String> received = new ArrayList<String>();
        IllegalArgumentException failure = new IllegalArgumentException("소비 오류");
        bus.subscribe(String.class, message -> {
            if (message.payload().isEmpty()) throw failure;
            received.add(message.payload());
        });
        assertThrows(MessageContractException.class, () -> bus.subscribe(String.class, m -> {}));
        MessageEnvelope<String> first = new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), null, "");
        bus.enqueue(first);
        bus.enqueue(new MessageEnvelope<>(UUID.randomUUID(), first.flowId(), null, 1));
        bus.enqueue(new MessageEnvelope<>(UUID.randomUUID(), first.flowId(), null, "다음"));
        for (int i = 0; i < 3; i++) assertTrue(bus.dispatchNext());
        assertFalse(bus.dispatchNext());
        assertEquals(first, bus.failed().getFirst().message());
        assertSame(failure, bus.failed().getFirst().cause());
        assertInstanceOf(MessageContractException.class, bus.failed().getLast().cause());
        assertEquals(List.of("다음"), received);
    }
}
