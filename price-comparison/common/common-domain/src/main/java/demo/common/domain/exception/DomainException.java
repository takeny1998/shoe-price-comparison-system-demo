package demo.common.domain.exception;

public abstract class DomainException extends RuntimeException {
    public DomainException(final String message) {
        super(message);
    }
}
