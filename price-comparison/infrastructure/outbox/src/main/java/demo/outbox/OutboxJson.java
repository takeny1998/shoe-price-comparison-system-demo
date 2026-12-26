package demo.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

public final class OutboxJson {
    private static final ObjectMapper MAPPER = JsonMapper.builder().addModule(new JavaTimeModule()).build();

    private OutboxJson() {}

    public static String write(final Object payload) {
        try {
            return MAPPER.writeValueAsString(payload);
        } catch (final JsonProcessingException failure) {
            throw new IllegalStateException("Outbox 데이터 직렬화에 실패했습니다.", failure);
        }
    }

    public static <T> T read(final String payload, final Class<T> type) {
        try {
            return MAPPER.readValue(payload, type);
        } catch (final JsonProcessingException failure) {
            throw new IllegalStateException("Outbox 데이터 역직렬화에 실패했습니다.", failure);
        }
    }
}
