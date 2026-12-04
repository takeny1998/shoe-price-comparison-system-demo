package kr.system.reselling.shoes.service.catalog.domain.exception;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.exception.DomainException;

public class CatalogDomainException extends DomainException {

    public CatalogDomainException(final @NonNull String message) {
        super(message);
    }

    public CatalogDomainException(final @NonNull String message, final @NonNull Throwable cause) {
        super(message, cause);
    }
}
