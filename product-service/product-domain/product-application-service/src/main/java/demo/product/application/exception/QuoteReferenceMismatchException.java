package demo.product.application.exception;

public class QuoteReferenceMismatchException extends ProductApplicationException {
    public QuoteReferenceMismatchException(final String message) {
        super(message);
    }

    public QuoteReferenceMismatchException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
