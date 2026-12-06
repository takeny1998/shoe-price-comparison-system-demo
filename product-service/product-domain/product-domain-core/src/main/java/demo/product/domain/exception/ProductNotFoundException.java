package demo.product.domain.exception;

import demo.common.domain.exception.DomainException;

public class ProductNotFoundException extends DomainException {
    public ProductNotFoundException(final String message) {
        super(message);
    }

    public ProductNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
