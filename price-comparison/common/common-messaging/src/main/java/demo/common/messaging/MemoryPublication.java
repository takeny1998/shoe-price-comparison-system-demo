package demo.common.messaging;

import demo.outbox.OutboxStatus;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.function.BiConsumer;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MemoryPublication {
    public static <M> void send(final M message, final BiConsumer<M, OutboxStatus> callback, final Runnable transport) {
        try {
            transport.run();
        } catch (final RuntimeException failure) {
            System.getLogger(MemoryPublication.class.getName()).log(System.Logger.Level.WARNING, "메모리 발행 실패", failure);
            callback.accept(message, OutboxStatus.FAILED);
            throw failure;
        }

        callback.accept(message, OutboxStatus.COMPLETED);
    }
}
