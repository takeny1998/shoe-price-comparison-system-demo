package demo.common.dataaccess.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@Converter(autoApply = false)
public class FailureMessagesConverter implements AttributeConverter<List<String>, String> {

    private static final char PRESENT = '~';
    private static final char SEPARATOR = ',';
    private static final char ESCAPE = '\\';

    @Override
    public String convertToDatabaseColumn(final @Nullable List<String> messages) {
        if (messages == null) {
            throw new IllegalArgumentException("저장할 실패 사유 목록이 누락됐습니다.");
        }

        if (messages.isEmpty()) {
            return "";
        }

        final StringBuilder result = new StringBuilder().append(PRESENT);

        for (int index = 0; index < messages.size(); index++) {
            final String message = messages.get(index);

            if (index > 0) {
                result.append(SEPARATOR);
            }

            for (int offset = 0; offset < message.length(); offset++) {
                final char character = message.charAt(offset);
                if (character == ESCAPE || character == SEPARATOR) {
                    result.append(ESCAPE);
                }

                result.append(character);
            }
        }

        return result.toString();
    }

    @Override
    public List<String> convertToEntityAttribute(final @Nullable String value) {
        if (value == null) {
            throw new IllegalArgumentException("저장된 실패 사유 목록이 누락됐습니다.");
        }

        if (value.isEmpty()) {
            return List.of();
        }

        if (value.charAt(0) != PRESENT) {
            throw new IllegalArgumentException("Invalid failure messages encoding.");
        }

        final List<String> messages = new ArrayList<>();
        final StringBuilder current = new StringBuilder();
        boolean escaped = false;

        for (int index = 1; index < value.length(); index++) {
            final char character = value.charAt(index);
            if (escaped) {
                if (character != SEPARATOR && character != ESCAPE) {
                    throw new IllegalArgumentException("Invalid failure messages escape sequence.");
                }

                current.append(character);
                escaped = false;
                continue;
            }

            if (character == ESCAPE) {
                escaped = true;
                continue;
            }

            if (character == SEPARATOR) {
                messages.add(current.toString());
                current.setLength(0);
                continue;
            }

            current.append(character);
        }

        if (escaped) {
            throw new IllegalArgumentException("Unterminated failure messages escape sequence.");
        }

        messages.add(current.toString());
        return List.copyOf(messages);
    }
}
