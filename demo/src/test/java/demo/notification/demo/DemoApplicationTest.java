package demo.notification.demo;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

class DemoApplicationTest {
    @Test
    void requiresBothMarketPricesAsPositiveWholeWonAmounts() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(
                    2, DemoApplication.run(output, "member", "5000", "60000", "0", "0", "110000"));
            assertEquals(
                    2,
                    DemoApplication.run(
                            output, "member", "5000", "60000", "0", "0", "0", "155000"));
            assertEquals(
                    2,
                    DemoApplication.run(
                            output, "member", "5000", "60000", "0", "0", "110000", "1.5"));
        }
        String trace = bytes.toString(StandardCharsets.UTF_8);
        assertFalse(trace.contains("견적 요청"));
        assertTrue(trace.contains("구매가 오류") && trace.contains("판매가 오류"), trace);
    }

    @Test
    void appliesTheDiscountToTheSuppliedPricesAtTheNotificationThreshold() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(
                    0,
                    DemoApplication.run(
                            output, "member", "5000", "60000", "0", "0", "110000", "155000"));
            String result = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(result.contains("구매 110,000원 · 판매 155,000원  →  공개 차액 45,000원"));
            assertTrue(
                    result.contains(
                            "회원 A  요청 시 할인 5,000원 · 평가 시 기준 50,000원"
                                    + System.lineSeparator()
                                    + "        판매 155,000원 − 실구매가 105,000원 = 수익 50,000원 → 전달 적격"));
            assertTrue(result.contains("회원 B  요청 시 할인 0원 · 평가 시 기준 60,000원" + System.lineSeparator()
                    + "        판매 155,000원 − 실구매가 110,000원 = 수익 45,000원 → 최소 수익 미달"));
            bytes.reset();
            assertEquals(
                    0,
                    DemoApplication.run(
                            output, "member", "5000", "60000", "0", "0", "110000", "154999"));
            assertTrue(
                    bytes.toString(StandardCharsets.UTF_8)
                            .contains(
                                    "회원 A  요청 시 할인 5,000원 · 평가 시 기준 50,000원"
                                            + System.lineSeparator()
                                            + "        판매 154,999원 − 실구매가 105,000원 = 수익 49,999원 →"
                                            + " 최소 수익 미달"));
        }
    }

    @Test
    void skipsQuotesWithoutAPositivePublicSpreadEvenIfDiscountWouldCreateProfit() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            for (String sale : java.util.List.of("109999", "110000")) {
                bytes.reset();
                assertEquals(
                        0,
                        DemoApplication.run(
                                output, "member", "60000", "0", "1", "0", "110000", sale));
                String result = bytes.toString(StandardCharsets.UTF_8);
                assertTrue(result.contains("공개할 차액이 없어 회원별 계산을 생략합니다."));
                assertFalse(result.contains("견적 요청"));
                assertFalse(result.contains("모의 전달"));
            }
        }
    }

    @Test
    void requestsTwoQuotesAndDeliversOnlyOne() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            DemoApplication.run(output);
        }
        String result = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(result.contains("회원 3명 중 견적 요청 2건"));
        assertTrue(result.contains("회원 A 수익 55000원, 기준 50000원, 전달 적격"));
        assertTrue(result.contains("회원 B 수익 50000원, 기준 60000원, 최소 수익 미달"));
        assertFalse(result.contains("회원 C 수익"));
        assertTrue(result.contains("회원 A 모의 전달 완료"));
        assertTrue(result.contains("전달 1건"));
    }

    @Test
    void replayChangesSubscribersAndRetriesOnlyTheFailedDelivery() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            DemoApplication.run(output, "member", "6000", "49000", "1", "1");
        }
        String result = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(result.contains("회원 A  요청 시 할인 6,000원 · 평가 시 기준 50,000원" + System.lineSeparator()
                + "        판매 150,000원 − 실구매가 94,000원 = 수익 56,000원 → 전달 적격"));
        assertTrue(result.contains("회원 B  요청 시 할인 0원 · 평가 시 기준 49,000원" + System.lineSeparator()
                + "        판매 150,000원 − 실구매가 100,000원 = 수익 50,000원 → 전달 적격"));
        assertTrue(
                result.contains(
                        "회원 C  요청 시 할인 10,000원 · 평가 시 기준 30,000원"
                                + System.lineSeparator()
                                + "        판매 150,000원 − 실구매가 90,000원 = 수익 60,000원 → 전달 적격"));
        assertEquals(java.util.List.of("회원 A 모의 전달 실패", "회원 B 모의 전달 완료",
                "회원 C 모의 전달 완료", "회원 A 모의 전달 완료"),
                result.lines()
                        .filter(line -> line.contains("모의 전달"))
                        .toList());
    }

    @Test
    void rejectsUnreadableThresholdBeforeRequestingQuotes() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(2, DemoApplication.run(output, "member", "5000", "na", "0", "0"));
        }
        String result = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(result.startsWith("회원 B 최소 수익 오류"));
        assertFalse(result.contains("견적 요청"));
    }

    @Test
    void rejectedQuoteHasNoProfitOrDeliveryToRetry() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, DemoApplication.run(output, "member", "100001", "50000", "0", "1"));
        }
        String trace = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(trace.contains("회원 A 견적 거절  →  할인액이 구매 가격 범위를 벗어났습니다."), trace);
        assertFalse(trace.contains("회원 A  요청 시 할인"));
        assertEquals(1, trace.lines().filter(line -> line.contains("실구매가")).count());
        assertFalse(trace.contains("회원 A 모의 전달"));
        assertFalse(trace.contains("다시 시도"));
        assertTrue(trace.contains("회원 B 모의 전달 완료"));
    }

    @Test
    void keepsTheRequestedDiscountButUsesTheNewMinimumWhenTheQuoteArrives() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, DemoApplication.run(output, "member", "5000", "50000", "0", "3"));
            String trace = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(trace.contains("회원 A  요청 시 할인 5,000원 · 평가 시 기준 60,000원"), trace);
            assertTrue(trace.contains("실구매가 95,000원 = 수익 55,000원 → 최소 수익 미달"), trace);
            assertFalse(trace.contains("회원 A 모의 전달"), trace);
            assertTrue(trace.contains("회원 B 모의 전달 완료"), trace);

            bytes.reset();
            assertEquals(0, DemoApplication.run(output, "member", "10000", "50000", "0", "3"));
            trace = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(trace.contains("실구매가 90,000원 = 수익 60,000원 → 전달 적격"), trace);
            assertTrue(trace.contains("회원 A 모의 전달 완료"), trace);
            assertTrue(trace.contains("회원 B 모의 전달 완료"), trace);
        }
    }

    @Test
    void memberAloneShowsTheDefaultBreakdownButDoesNotGuessMissingSettings() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, DemoApplication.run(output, "member"));
            String direct = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(direct.contains("계산 대상  →  [A, B]"));
            assertTrue(direct.contains("회원 A 모의 전달 완료"));
            assertTrue(direct.contains("최소 수익 미달"));
            bytes.reset();
            assertEquals(0, DemoApplication.run(output, "member", "5000", "60000", "0", "0"));
            assertEquals(direct, bytes.toString(StandardCharsets.UTF_8));
            bytes.reset();
            assertEquals(2, DemoApplication.run(output, "member", "5000"));
            assertFalse(bytes.toString(StandardCharsets.UTF_8).contains("견적 요청"));
        }
    }

    @Test
    void distinguishesInvalidDiscountFromUnknownSubscription() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(2, DemoApplication.run(output, "member", "5,000", "60000", "0", "0"));
            assertTrue(bytes.toString(StandardCharsets.UTF_8).startsWith("회원 A 할인액 오류"));
            bytes.reset();
            assertEquals(2, DemoApplication.run(output, "member", "0", "0", "2", "0"));
            assertTrue(bytes.toString(StandardCharsets.UTF_8).startsWith("회원 C 구독 오류"));
        }
    }

    @Test
    void unsubscribingWhileWaitingSuppressesOnlyTheFormerSubscriber() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, DemoApplication.run(output, "member", "5000", "50000", "0", "2"));
        }
        String trace = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(trace.contains("수익 55,000원 → 구독 해제"), trace);
        assertEquals(java.util.List.of("회원 B 모의 전달 완료"),
                trace.lines()
                        .filter(line -> line.contains("모의 전달"))
                        .toList());
    }
}
