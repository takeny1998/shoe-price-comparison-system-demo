package demo.replacement.domain.exception;

import demo.common.domain.exception.DomainException;

public class ReplacementNotFoundException extends DomainException {
    public ReplacementNotFoundException(final String message) {
        super(message);
    }

    public ReplacementNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
