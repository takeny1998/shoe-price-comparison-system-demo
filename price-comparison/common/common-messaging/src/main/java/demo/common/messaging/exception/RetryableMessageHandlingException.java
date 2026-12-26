package demo.common.messaging.exception;

public class RetryableMessageHandlingException extends RuntimeException {
    public RetryableMessageHandlingException(final String message) {
        super(message);
    }

    public RetryableMessageHandlingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
