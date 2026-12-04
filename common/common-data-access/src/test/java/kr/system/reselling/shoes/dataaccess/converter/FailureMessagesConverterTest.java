package kr.system.reselling.shoes.dataaccess.converter;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FailureMessagesConverterTest {

    private final FailureMessagesConverter converter = new FailureMessagesConverter();

    @Test
    void emptyListRoundTrip() {
        assertRoundTrip(List.of(), "");
    }

    @Test
    void singleMessageRoundTrip() {
        assertRoundTrip(List.of("A"), "~A");
    }

    @Test
    void multipleMessagesRoundTrip() {
        assertRoundTrip(List.of("A", "B"), "~A,B");
    }

    @Test
    void commaContainingMessageRoundTrip() {
        assertRoundTrip(List.of("A,B"), "~A\\,B");
    }

    @Test
    void backslashContainingMessageRoundTrip() {
        assertRoundTrip(List.of("A\\B"), "~A\\\\B");
    }

    @Test
    void emptyStringElementRoundTrip() {
        assertRoundTrip(List.of(""), "~");
        assertRoundTrip(List.of("", ""), "~,");
    }

    @Test
    void trailingSeparatorRoundTrip() {
        assertRoundTrip(List.of("A", ""), "~A,");
    }

    @Test
    void invalidEscapeIsRejected() {
        assertThatThrownBy(() -> converter.convertToEntityAttribute("~A\\x"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid failure messages escape sequence.");
    }

    @Test
    void unterminatedEscapeIsRejected() {
        assertThatThrownBy(() -> converter.convertToEntityAttribute("~A\\"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unterminated failure messages escape sequence.");
    }

    private void assertRoundTrip(final List<String> source, final String encoded) {
        assertThat(converter.convertToDatabaseColumn(source)).isEqualTo(encoded);
        assertThat(converter.convertToEntityAttribute(encoded)).isEqualTo(source);
    }
}
