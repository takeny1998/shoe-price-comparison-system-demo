package demo.asis;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.Map;

class SingleFlowTest {
    @Test
    void 상품이_하나면_여섯_번의_호출이_차례로_끝나야_비교한다() {
        SingleFlow.Result result = SingleFlow.run(1, 1, 3);

        assertEquals(6, result.calls());
        assertEquals(6, result.firstComparedAt());
        assertEquals(6, result.lastComparedAt());
        assertEquals(4, result.oldestPriceAge());
        assertEquals(Map.of("식별 전", 0L, "시장 A까지 식별", 0L, "시장 B까지 식별", 1L,
                        "시장 C까지 식별", 0L, "비교까지 끝남", 0L),
                result.progress());
    }

    @Test
    void 검색이_한도를_먼저_쓰면_상세_조회가_밀린다() {
        LimitedMarketApi api = new LimitedMarketApi(60);

        assertEquals(60, api.call(0));
        assertEquals(120, api.call(0));
        assertEquals(180, api.call(60));
        assertEquals(360, api.call(300));
    }
}
