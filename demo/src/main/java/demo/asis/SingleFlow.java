package demo.asis;

import lombok.Builder;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.stream.IntStream;

/** 처음 구조. 상품마다 구매시장 A, B, C의 검색, 식별, 상세 조회를 차례로 마쳐야 가격을 비교한다. */
public final class SingleFlow {
    private static final List<String> MARKETS = List.of("A", "B", "C");

    /** 시장마다 검색 한 번, 상세 조회 한 번. 검색이 끝나면 상품을 식별한다. */
    private static final int STEPS = MARKETS.size() * 2;

    private record Call(double requestedAt, int product, int step) {}

    /** 시각은 시작한 뒤 지난 분이다. */
    @Builder
    public record Result(
            int calls,
            double firstComparedAt,
            double lastComparedAt,
            double oldestPriceAge,
            Map<String, Long> progress) {}

    private final double[][] finishedAt;

    private SingleFlow(final int products) {
        finishedAt = new double[products][STEPS];
    }

    public static Result run(final int products, final int callsPerMinute, final int identificationChangedAt) {
        final SingleFlow flow = new SingleFlow(products);
        flow.callMarkets(callsPerMinute);
        return flow.result(identificationChangedAt);
    }

    private void callMarkets(final int callsPerMinute) {
        final List<LimitedMarketApi> markets =
                MARKETS.stream().map(market -> new LimitedMarketApi(60.0 / callsPerMinute)).toList();
        final PriorityQueue<Call> waiting =
                new PriorityQueue<>(Comparator.comparingDouble(Call::requestedAt).thenComparingInt(Call::product));
        IntStream.range(0, finishedAt.length).forEach(product -> waiting.add(new Call(0, product, 0)));

        for (Call call = waiting.poll(); call != null; call = waiting.poll()) {
            final double answeredAt = markets.get(call.step() / 2).call(call.requestedAt());
            finishedAt[call.product()][call.step()] = answeredAt;
            if (call.step() + 1 < STEPS) {
                waiting.add(new Call(answeredAt, call.product(), call.step() + 1));
            }
        }
    }

    private Result result(final int identificationChangedAt) {
        final int compared = STEPS - 1;
        final int firstPrice = 1;
        return Result.builder()
                .calls(finishedAt.length * STEPS)
                .firstComparedAt(Arrays.stream(finishedAt).mapToDouble(row -> row[compared]).min().orElseThrow() / 60)
                .lastComparedAt(Arrays.stream(finishedAt).mapToDouble(row -> row[compared]).max().orElseThrow() / 60)
                .oldestPriceAge(Arrays.stream(finishedAt).mapToDouble(row -> row[compared] - row[firstPrice])
                        .max().orElseThrow() / 60)
                .progress(progressAt(identificationChangedAt * 60.0))
                .build();
    }

    /** 그 시각에 상품이 어느 시장까지 식별을 마쳤는지 센다. */
    private Map<String, Long> progressAt(final double time) {
        final Map<String, Long> progress = new LinkedHashMap<>();
        progress.put("식별 전", 0L);
        MARKETS.forEach(market -> progress.put("시장 " + market + "까지 식별", 0L));
        progress.put("비교까지 끝남", 0L);
        for (final double[] product : finishedAt) {
            final int finished = (int) Arrays.stream(product).filter(at -> at <= time).count();
            progress.merge(stage(finished), 1L, Long::sum);
        }
        return progress;
    }

    private static String stage(final int finished) {
        if (finished == 0) {
            return "식별 전";
        }
        return finished == STEPS ? "비교까지 끝남" : "시장 " + MARKETS.get((finished - 1) / 2) + "까지 식별";
    }
}
