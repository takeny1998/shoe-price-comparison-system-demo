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
}
