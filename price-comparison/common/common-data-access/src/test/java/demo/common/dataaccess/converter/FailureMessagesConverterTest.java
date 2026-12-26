package demo.common.dataaccess.converter;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FailureMessagesConverterTest {
    private final FailureMessagesConverter converter = new FailureMessagesConverter();

    @Test
    void distinguishesEmptyListFromEmptyMessageAndPreservesEscapes() {
        for (var messages : List.of(List.<String>of(), List.of(""), List.of("a,b", "\\", "", "a,b"))) {
            assertEquals(messages, converter.convertToEntityAttribute(converter.convertToDatabaseColumn(messages)));
        }
    }

    @Test
    void rejectsInvalidEncoding() {
        for (String value : List.of("a", "~\\x", "~\\")) {
            assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute(value));
        }
    }
}
