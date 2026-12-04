package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

public record ProductMarketId(@NonNull String marketCode, @NonNull String marketProductCode) { }
