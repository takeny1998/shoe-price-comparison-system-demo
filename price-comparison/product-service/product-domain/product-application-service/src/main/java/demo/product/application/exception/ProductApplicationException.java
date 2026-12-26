package demo.product.application.exception;

public class ProductApplicationException extends RuntimeException {
    public ProductApplicationException(final String message) {
        super(message);
    }

    public ProductApplicationException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
