package kr.system.reselling.shoes.service.integration.domain.exception;

import org.jspecify.annotations.NonNull;

public class IntegrationApplicationException extends RuntimeException {

    public IntegrationApplicationException(final @NonNull String message) {
        super(message);
    }

    public IntegrationApplicationException(final @NonNull String message, final @NonNull Throwable cause) {
        super(message, cause);
    }
}
