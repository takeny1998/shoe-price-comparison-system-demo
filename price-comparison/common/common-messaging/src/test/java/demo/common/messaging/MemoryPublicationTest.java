package demo.common.messaging;

import static org.junit.jupiter.api.Assertions.*;

import demo.outbox.OutboxStatus;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

class MemoryPublicationTest {
    @Test
    void callbackFailureDoesNotReclassifySuccessfulTransport() {
        ArrayList<OutboxStatus> states = new ArrayList<OutboxStatus>();
        assertThrows(IllegalStateException.class, () -> MemoryPublication.send("회신", (m, state) -> {
            states.add(state);
            throw new IllegalStateException("저장 오류");
        }, () -> {}));
        assertEquals(List.of(OutboxStatus.COMPLETED), states);
    }

    @Test
    void transportFailureReportsFailed() {
        ArrayList<OutboxStatus> states = new ArrayList<OutboxStatus>();
        IllegalStateException failure = new IllegalStateException("발행 오류");
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () ->
                MemoryPublication.send("회신", (m, state) -> states.add(state), () -> { throw failure; }));
        assertSame(failure, thrown);
        assertEquals(List.of(OutboxStatus.FAILED), states);
    }
}
