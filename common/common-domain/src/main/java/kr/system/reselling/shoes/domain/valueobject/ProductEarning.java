package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

public record ProductEarning(
        @NonNull Money earningAmount) {
}
