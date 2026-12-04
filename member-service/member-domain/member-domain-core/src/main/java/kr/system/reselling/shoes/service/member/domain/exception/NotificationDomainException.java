package kr.system.reselling.shoes.service.member.domain.exception;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.exception.DomainException;

public class NotificationDomainException extends DomainException {
    public NotificationDomainException(final @NonNull String message) { super(message); }
    public NotificationDomainException(final @NonNull String message, final @NonNull Throwable cause) { super(message, cause); }
}
