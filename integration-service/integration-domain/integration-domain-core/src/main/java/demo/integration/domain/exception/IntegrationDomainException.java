package demo.integration.domain.exception;

import demo.common.domain.exception.DomainException;

public final class IntegrationDomainException extends DomainException {
    public IntegrationDomainException(final String message) {
        super(message);
    }
}
