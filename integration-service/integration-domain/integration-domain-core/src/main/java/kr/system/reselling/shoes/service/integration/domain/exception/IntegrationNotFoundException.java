package kr.system.reselling.shoes.service.integration.domain.exception;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.exception.DomainException;

public class IntegrationNotFoundException extends DomainException {

    public IntegrationNotFoundException(@NonNull String message) {
        super(message);
    }

    public IntegrationNotFoundException(@NonNull String message, @NonNull Throwable cause) {
        super(message, cause);
    }
}
