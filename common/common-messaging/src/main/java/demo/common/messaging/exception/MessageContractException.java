package demo.common.messaging.exception;

public class MessageContractException extends RuntimeException {
    public MessageContractException(final String message) {
        super(message);
    }

    public MessageContractException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
