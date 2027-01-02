package demo.asis;

import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** 사이즈마다 가격을 하나씩 두고, 아직 맞는 가격인지 확인하지 않고 바로 비교한다. */
public final class UncheckedPrices {
    public record Prices(@Nullable Long buying, @Nullable Long selling, @Nullable Long spread) {}

    private final Map<Integer, Long> buying = new HashMap<>();

    private final Map<Integer, Long> selling = new HashMap<>();

    private @Nullable Long held;

    public Prices buy(final int size, final long won) {
        buying.put(size, won);
        return find(size);
    }

    /** 반영하고 비교하기 전에 멈춘다. */
    public void hold(final int size, final long won) {
        buying.put(size, won);
        held = won;
    }

    /** 멈춘 사이 새 가격이 왔는지 확인하지 않고, 반영하던 가격으로 비교한다. */
    public Prices resume(final int size) {
        if (held == null) {
            throw new IllegalStateException("보류 중인 비교가 없습니다.");
        }
        final Prices compared = compare(held, selling.get(size));
        held = null;
        return compared;
    }

    public Prices sell(final int size, final long won) {
        selling.put(size, won);
        return find(size);
    }

    /** 고친 사이즈에 새로 쓰기만 하고, 먼저 쓴 사이즈는 그대로 둔다. */
    public Prices correct(final int from, final int to) {
        final Long won = buying.get(from);
        if (won == null) {
            throw new IllegalStateException("구매가를 먼저 수집하세요.");
        }
        buying.put(to, won);
        return find(from);
    }

    private Prices find(final int size) {
        return compare(buying.get(size), selling.get(size));
    }

    private static Prices compare(final @Nullable Long bought, final @Nullable Long sold) {
        final Long spread = bought == null || sold == null || sold <= bought ? null : Long.valueOf(sold - bought);
        return new Prices(bought, sold, spread);
    }
}
