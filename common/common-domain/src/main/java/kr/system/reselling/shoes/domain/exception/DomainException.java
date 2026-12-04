package kr.system.reselling.shoes.domain.exception;

import org.jspecify.annotations.NonNull;

public abstract class DomainException extends RuntimeException {

    public DomainException(@NonNull String message) {
        super(message);
    }

    public DomainException(@NonNull String message, @NonNull Throwable cause) {
        super(message, cause);
    }
}
