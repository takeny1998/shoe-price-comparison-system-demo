package demo.common.domain;

import java.util.Objects;

public record ProductMarketId(String marketCode, String marketProductCode) {
    public ProductMarketId {
        Objects.requireNonNull(marketCode);
        Objects.requireNonNull(marketProductCode);
    }
}
