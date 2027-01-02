package demo.notification.domain.exception;

public final class NotificationDomainException extends IllegalArgumentException {
    public NotificationDomainException(final String message) {
        super(message);
    }
}
