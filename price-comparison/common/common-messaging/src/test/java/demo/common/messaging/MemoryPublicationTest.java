package demo.common.messaging;

import demo.outbox.OutboxStatus;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MemoryPublicationTest {
    @Test
    void callbackFailureDoesNotReclassifySuccessfulTransport() {
        var states = new ArrayList<OutboxStatus>();
        assertThrows(IllegalStateException.class, () -> MemoryPublication.send("회신", (m, state) -> {
            states.add(state);
            throw new IllegalStateException("저장 오류");
        }, () -> {}));
        assertEquals(List.of(OutboxStatus.COMPLETED), states);
    }

    @Test
    void transportFailureReportsFailed() {
        var states = new ArrayList<OutboxStatus>();
        MemoryPublication.send("회신", (m, state) -> states.add(state), () -> {
            throw new IllegalStateException("발행 오류");
        });
        assertEquals(List.of(OutboxStatus.FAILED), states);
    }
}
