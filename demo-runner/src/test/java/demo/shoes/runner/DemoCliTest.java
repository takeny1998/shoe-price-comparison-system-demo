package demo.shoes.runner;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoCliTest {
    @Test
    void runsTheNormalScenarioThroughTheCliComposition() {
        var bytes = new ByteArrayOutputStream();
        DemoCli.run("S01", new PrintStream(bytes, true, StandardCharsets.UTF_8));
        var output = bytes.toString(StandardCharsets.UTF_8);

        assertTrue(output.contains("합성 구매가 129000 / 판매가 135000 / 정책 미반영 차익 6000"), output);
        assertTrue(output.lines().anyMatch(line -> line.contains("MARKET_A") && line.contains("OBS-S01-A")), output);
        assertTrue(output.lines().anyMatch(line -> line.contains("MARKET_B") && line.contains("OBS-S01-B")), output);
        assertTrue(output.lines().filter(line -> line.startsWith("Outbox ") && line.contains("status=SENT")).count() == 1,
                output);
    }
}
