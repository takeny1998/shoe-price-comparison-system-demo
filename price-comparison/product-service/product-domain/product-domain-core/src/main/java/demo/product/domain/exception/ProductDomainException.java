package demo.product.domain.exception;

import demo.common.domain.exception.DomainException;

public class ProductDomainException extends DomainException {
    public ProductDomainException(final String message) {
        super(message);
    }

    public ProductDomainException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
