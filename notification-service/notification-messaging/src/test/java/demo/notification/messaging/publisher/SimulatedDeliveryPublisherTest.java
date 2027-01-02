package demo.notification.messaging.publisher;

import static org.junit.jupiter.api.Assertions.*;

import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.Quote;
import demo.notification.domain.valueobject.Quote.Calculated;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

class SimulatedDeliveryPublisherTest {
    @Test
    void anotherRecipientDoesNotConsumeTheFirstFailureForA() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            SimulatedDeliveryPublisher channel = new SimulatedDeliveryPublisher(out, true);
            Calculated a =
                    Quote.Calculated.builder()
                            .key(new Key("기회", "A"))
                            .netCostWon(95)
                            .profitWon(55)
                            .build();
            assertTrue(
                    channel.send(
                            Quote.Calculated.builder()
                                    .key(new Key("기회", "B"))
                                    .netCostWon(100)
                                    .profitWon(50)
                                    .build()));
            assertFalse(channel.send(a));
            assertTrue(channel.send(a));
        }
        assertEquals(List.of("회원 B 모의 전달 완료", "회원 A 모의 전달 실패", "회원 A 모의 전달 완료"),
                bytes.toString(StandardCharsets.UTF_8).lines().toList());
    }
}
