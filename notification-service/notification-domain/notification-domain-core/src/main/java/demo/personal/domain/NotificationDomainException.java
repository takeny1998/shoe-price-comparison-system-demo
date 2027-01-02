package demo.personal.domain;

public final class NotificationDomainException extends IllegalArgumentException {
    public NotificationDomainException(String message) {
        super(message);
    }
}
