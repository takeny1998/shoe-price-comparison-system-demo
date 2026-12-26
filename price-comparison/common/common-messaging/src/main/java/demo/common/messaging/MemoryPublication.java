package demo.common.messaging;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MemoryPublication {
    public static <M> void send(final M message, final BiConsumer<M, OutboxStatus> callback, final Runnable transport) {
        final OutboxStatus status;
        try {
            transport.run();
            status = OutboxStatus.COMPLETED;
        } catch (final RuntimeException failure) {
            System.getLogger(MemoryPublication.class.getName()).log(System.Logger.Level.WARNING, "메모리 발행 실패", failure);
            callback.accept(message, OutboxStatus.FAILED);
            return;
        }
        callback.accept(message, status);
    }
}
