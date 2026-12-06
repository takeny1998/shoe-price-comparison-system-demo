package demo.catalog.domain.exception;

import demo.common.domain.exception.DomainException;

public class CatalogDomainException extends DomainException {
    public CatalogDomainException(final String message) {
        super(message);
    }

    public CatalogDomainException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
