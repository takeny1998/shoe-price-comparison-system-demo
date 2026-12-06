package demo.product.application;

import demo.product.application.ports.output.transaction.ProductTransaction;
import java.util.function.Supplier;

final class DirectProductTransaction implements ProductTransaction {
    @Override
    public <T> T execute(final Supplier<T> operation) {
        return operation.get();
    }
}
