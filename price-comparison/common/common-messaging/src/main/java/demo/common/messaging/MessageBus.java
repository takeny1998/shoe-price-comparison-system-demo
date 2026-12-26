package demo.common.messaging;

import java.util.Optional;
import java.util.function.Consumer;

public interface MessageBus {
    <T> void subscribe(Class<T> type, Consumer<MessageEnvelope<T>> handler);

    void enqueue(MessageEnvelope<?> message);

    Optional<MessageEnvelope<?>> poll();

    boolean dispatchNext();
}
