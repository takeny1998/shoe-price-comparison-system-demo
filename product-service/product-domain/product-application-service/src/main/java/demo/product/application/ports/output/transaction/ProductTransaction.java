package demo.product.application.ports.output.transaction;

import java.util.function.Supplier;

public interface ProductTransaction {
    <T> T execute(Supplier<T> operation);

    default void execute(final Runnable operation) {
        execute(() -> {
            operation.run();
            return Boolean.TRUE;
        });
    }
}
