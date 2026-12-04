package kr.system.reselling.shoes.saga;

import org.jspecify.annotations.NonNull;

public interface SagaStep<T> {
    void process(@NonNull T data);
    void rollback(@NonNull T data);
}
