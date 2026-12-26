package demo.integration.domain.exception;

import demo.common.domain.exception.DomainException;

public class IntegrationNotFoundException extends DomainException {
    public IntegrationNotFoundException(final String message) {
        super(message);
    }

    public IntegrationNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
