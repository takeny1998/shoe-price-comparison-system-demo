package demo.notification.domain.exception;

public final class NotificationDomainException extends IllegalArgumentException {
    public NotificationDomainException(String message) {
        super(message);
    }
}
