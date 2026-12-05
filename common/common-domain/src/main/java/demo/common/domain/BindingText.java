package demo.common.domain;

import java.util.Objects;

public record BindingText(String value) {
    public BindingText {
        Objects.requireNonNull(value);
    }
}
