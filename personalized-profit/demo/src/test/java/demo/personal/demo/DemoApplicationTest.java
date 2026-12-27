package demo.personal.demo;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class DemoApplicationTest {
    @Test
    void requestsTwoQuotesAndDeliversOnlyOne() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            DemoApplication.run(output);
        }
        var result = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(result.contains("회원 3명 중 견적 요청 2건"));
        assertTrue(result.contains("회원 A 수익 55000원, 기준 50000원, 전달 적격"));
        assertTrue(result.contains("회원 B 수익 50000원, 기준 60000원, 최소 수익 미달"));
        assertFalse(result.contains("회원 C 수익"));
        assertTrue(result.contains("회원 A 모의 전달 완료"));
        assertTrue(result.contains("전달 1건"));
    }

    @Test
    void replayChangesSubscribersAndRetriesOnlyTheFailedDelivery() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            DemoApplication.run(output, "member", "6000", "49000", "1", "1");
        }
        var result = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(result.contains("회원 A 수익 56000원"));
        assertTrue(result.contains("회원 B 수익 50000원, 기준 49000원, 전달 적격"));
        assertTrue(result.contains("회원 C 수익 60000원"));
        assertEquals(java.util.List.of("회원 A 모의 전달 실패", "회원 B 모의 전달 완료",
                "회원 C 모의 전달 완료", "회원 A 모의 전달 완료"),
                result.lines().filter(line -> line.contains("모의 전달")).toList());
    }

    @Test
    void rejectsUnreadableThresholdBeforeRequestingQuotes() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(2, DemoApplication.run(output, "member", "5000", "na", "0", "0"));
        }
        var result = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(result.contains("회원B최소수익"));
        assertFalse(result.contains("견적 요청"));
    }

    @Test
    void rejectedQuoteHasNoProfitOrDeliveryToRetry() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, DemoApplication.run(output, "member", "100001", "50000", "0", "1"));
        }
        var trace = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(trace.contains("회원 A 견적 거절  →  할인액이 구매 가격 범위를 벗어났습니다."), trace);
        assertFalse(trace.contains("회원 A 수익"));
        assertFalse(trace.contains("회원 A 모의 전달"));
        assertFalse(trace.contains("다시 시도"));
        assertTrue(trace.contains("회원 B 모의 전달 완료"));
    }
}
