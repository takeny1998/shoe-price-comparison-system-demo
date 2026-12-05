package demo.common.domain.valueobject;

import java.util.Locale;

public record BindingText(String value) {
    public BindingText {
        value = value.toUpperCase(Locale.ROOT);
    }
}
