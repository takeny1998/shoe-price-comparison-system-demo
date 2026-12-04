package kr.system.reselling.shoes.service.product.domain.exception;

import org.jspecify.annotations.NonNull;

public class ProductApplicationException extends RuntimeException {

    public ProductApplicationException(final @NonNull String message) {
        super(message);
    }

    public ProductApplicationException(final @NonNull String message, final @NonNull Throwable cause) {
        super(message, cause);
    }
}
