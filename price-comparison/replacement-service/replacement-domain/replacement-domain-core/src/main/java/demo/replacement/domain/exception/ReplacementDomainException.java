package demo.replacement.domain.exception;

import demo.common.domain.exception.DomainException;

public final class ReplacementDomainException extends DomainException {
    public ReplacementDomainException(final String message) {
        super(message);
    }
}
