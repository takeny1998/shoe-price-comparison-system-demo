package demo.personal.messaging;

import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest.Key;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SimulatedDeliveryPublisherTest {
    @Test
    void anotherRecipientDoesNotConsumeTheFirstFailureForA() {
        var bytes = new ByteArrayOutputStream();
        try (var out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            var channel = new SimulatedDeliveryPublisher(out, true);
            var a = new Quote.Calculated(new Key("기회", "A"), 95, 55);
            assertTrue(channel.send(new Quote.Calculated(new Key("기회", "B"), 100, 50)));
            assertFalse(channel.send(a));
            assertTrue(channel.send(a));
        }
        assertEquals(List.of("회원 B 모의 전달 완료", "회원 A 모의 전달 실패", "회원 A 모의 전달 완료"),
                bytes.toString(StandardCharsets.UTF_8).lines().toList());
    }
}
