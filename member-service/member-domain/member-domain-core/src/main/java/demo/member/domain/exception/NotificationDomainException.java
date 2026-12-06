package demo.member.domain.exception;

import demo.common.domain.exception.DomainException;

public class NotificationDomainException extends DomainException {
    public NotificationDomainException(final String message) {
        super(message);
    }

    public NotificationDomainException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
