package demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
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
                        "10만 원은 취소, 지금 구매가는 120,000원",
                        "12만 원은 취소, 지금 구매가는 100,000원",
                        "되돌린 가격은 지난 가격이라 비교에서 뺍니다. 차액 없음")),
                Arguments.of(3, List.of(
                        "260 차액 50,000원",
                        "260 구매가 없음. 이미 기록한 차액 50,000원",
                        "265 차액 60,000원")),
                Arguments.of(4, List.of(
                        "남는 상품 0건, 회원별 계산 0건",
                        "가장 좋은 할인으로 차액 16,000원, 회원별 계산 2건",
                        "회원 A: 실구매가 115,000원, 수익 5,000원, 최소 수익 5,000원",
                        "회원 B: 실구매가 120,000원, 수익 0원, 최소 수익 5,000원",
                        "알림 A")),
                Arguments.of(5, List.of(
                        "회원 A: 실구매가 95,000원, 수익 55,000원, 최소 수익 60,000원",
                        "알림 없음")),
                Arguments.of(6, List.of(
                        "저장된 알림 A",
                        "다시 계산한 회원 B, 알림 A, B")),
                Arguments.of(7, List.of(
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
    void 없는_번호는_거절한다() {
        assertThrows(IllegalArgumentException.class, () -> output(UseCases.COUNT + 1));
    }

    private static String output(int number) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        UseCases.run(number, new PrintStream(bytes, true, StandardCharsets.UTF_8));
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
