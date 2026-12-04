package kr.system.reselling.shoes.application.exception;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import lombok.Builder;

public record ErrorDTO(@NonNull String code, @Nullable String message) {

    @Builder
    public ErrorDTO {}
}
