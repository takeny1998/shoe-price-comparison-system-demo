package demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

class UseCasesTest {
    private static final String RESULT = "결과    → ";

    static Stream<Arguments> results() {
        return Stream.of(
                Arguments.of(1, List.of(
                        "차액 30,000원, 50,000원. 사용한 판매가 1건",
                        "저장된 구매가 100,000원, 차액 없음")),
                Arguments.of(2, List.of(
                        "지금 구매가 120,000원. 시장은 이 가격을 10만 원 반영이 쓴 것이 아니라서 그대로 둡니다",
                        "지금 구매가 100,000원. 시장은 12만 원 반영이 쓴 가격을 이전 가격으로 되돌립니다",
                        "되돌린 가격은 지난 가격이라 비교에서 뺍니다. 차액 없음")),
                Arguments.of(3, List.of(
                        "260 차액 50,000원",
                        "260 구매가 없음. 이미 기록한 차액 50,000원",
                        "265 차액 60,000원",
                        "265로 옮긴 교체를 취소합니다. 260 구매가 100,000원")),
                Arguments.of(4, List.of(
                        "남는 상품 0건, 회원별 계산 0건",
                        "가장 좋은 할인으로 차액 16,000원, 회원별 계산 2건",
                        "회원 A: 실구매가 115,000원, 수익 5,000원, 최소 수익 5,000원",
                        "회원 B: 실구매가 120,000원, 수익 0원, 최소 수익 5,000원",
                        "알림 A")),
                Arguments.of(5, List.of(
                        "저장된 알림 A",
                        "다시 계산한 회원 B, 알림 A, B")),
                Arguments.of(6, List.of(
                        "첫 번째 전송: 알림 B",
                        "두 번째 전송: 알림 A",
                        "세 번째 전송: 알림 없음")));
    }

    @ParameterizedTest
    @MethodSource("results")
    void 상황마다_정해진_결과를_보여_준다(int number, List<String> expected) {
        String text = output(number);

        assertTrue(text.startsWith(number + ". "), text);
        assertEquals(expected, text.lines()
                .filter(line -> line.startsWith(RESULT))
                .map(line -> line.substring(RESULT.length()))
                .toList());
    }

    @Test
    void 새_가격이_오면_서비스들이_실제로_주고받은_메시지를_보여_준다() {
        List<String> messages = output(2).lines()
                .filter(line -> line.startsWith("메시지  "))
                .map(line -> line.substring("메시지  ".length()))
                .toList();

        assertEquals(List.of(
                "수집 → 교체  100,000원을 새로 수집했습니다",
                "교체 → 시장  100,000원을 반영해 주세요",
                "시장 → 교체  반영했습니다",
                "교체 → 수집  100,000원이 아직 최신인가요?",
                "수집 → 교체  아니요. 요청한 수집이 현재 수집이 아닙니다.",
                "교체 → 시장  100,000원 반영을 취소해 주세요",
                "시장 → 교체  취소했습니다",
                "교체 → 수집  120,000원이 아직 최신인가요?",
                "수집 → 교체  아니요. 요청한 수집이 현재 수집이 아닙니다.",
                "교체 → 시장  120,000원 반영을 취소해 주세요",
                "시장 → 교체  취소했습니다"), messages);
    }

    @Test
    void 화면에_적은_테스트가_실제로_있다() {
        List<String> tests = Arrays.stream(NotebookTest.class.getDeclaredMethods()).map(Method::getName).toList();
        for (int number = 1; number <= UseCases.COUNT; number++) {
            Matcher shown = Pattern.compile("NotebookTest\\.([\\w가-힣]+)").matcher(output(number));
            assertTrue(shown.find());
            do {
                assertTrue(tests.contains(shown.group(1)), shown.group(1));
            } while (shown.find());
        }
    }

    @Test
    void 화면에_적은_코드가_실제로_있다() throws IOException {
        List<Path> sources;
        try (Stream<Path> files = Files.walk(Path.of(".."))) {
            sources = files.filter(path -> path.toString().endsWith(".java")).toList();
        }
        for (int number = 1; number <= UseCases.COUNT; number++) {
            List<MatchResult> places = Pattern.compile("(?:수집|교체|시장|알림): (\\w+)\\.(\\w+)")
                    .matcher(output(number)).results().toList();
            assertFalse(places.isEmpty());
            for (MatchResult place : places) {
                Path source = sources.stream()
                        .filter(path -> path.endsWith(place.group(1) + ".java"))
                        .findFirst().orElseThrow();
                assertTrue(Files.readString(source).contains(" " + place.group(2) + "("), place.group());
            }
        }
    }

    @Test
    void 없는_번호는_거절한다() {
        assertThrows(IllegalArgumentException.class, () -> output(UseCases.COUNT + 1));
    }

    private static String output(int number) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        UseCases.run(number, new PrintStream(bytes, true, StandardCharsets.UTF_8));
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
