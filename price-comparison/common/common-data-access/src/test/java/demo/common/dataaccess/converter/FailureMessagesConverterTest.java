package demo.common.dataaccess.converter;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.List;

class FailureMessagesConverterTest {
    private final FailureMessagesConverter converter = new FailureMessagesConverter();

    @Test
    void distinguishesEmptyListFromEmptyMessageAndPreservesEscapes() {
        for (List<String> messages : List.of(List.<String>of(), List.of(""), List.of("a,b", "\\", "", "a,b"))) {
            assertEquals(messages, converter.convertToEntityAttribute(converter.convertToDatabaseColumn(messages)));
        }
    }

    @Test
    void distinguishesMissingStorageValuesFromAnEmptyFailureList() {
        assertThrows(IllegalArgumentException.class, () -> converter.convertToDatabaseColumn(null));
        assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute(null));
        assertEquals("", converter.convertToDatabaseColumn(List.of()));
        assertEquals(List.of(), converter.convertToEntityAttribute(""));
    }

    @Test
    void rejectsInvalidEncoding() {
        for (String value : List.of("a", "~\\x", "~\\")) {
            assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute(value));
        }
    }
}
