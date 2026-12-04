package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

import java.util.Locale;

public record BindingText(@NonNull String value) {

    public BindingText {
        value = value.toUpperCase(Locale.ROOT);
    }
}
