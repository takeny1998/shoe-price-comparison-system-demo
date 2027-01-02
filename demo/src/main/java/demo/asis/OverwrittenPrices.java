package demo.asis;

import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** 사이즈마다 가격을 하나씩 두고 끝나는 대로 덮어쓴다. 아직 맞는 가격인지 확인하지 않는다. */
public final class OverwrittenPrices {
    public record Prices(@Nullable Long buying, @Nullable Long selling, @Nullable Long spread) {}

    private final Map<Integer, Long> buying = new HashMap<>();

    private final Map<Integer, Long> selling = new HashMap<>();

    public Prices buy(final int size, final long won) {
        buying.put(size, won);
        return find(size);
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
        final Long bought = buying.get(size);
        final Long sold = selling.get(size);
        final Long spread = bought == null || sold == null || sold <= bought ? null : Long.valueOf(sold - bought);
        return new Prices(bought, sold, spread);
    }
}
