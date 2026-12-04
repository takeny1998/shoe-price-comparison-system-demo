package kr.system.reselling.shoes.service.catalog.domain.exception;

import org.jspecify.annotations.NonNull;

public class CatalogNotFoundException extends CatalogDomainException {

    public CatalogNotFoundException(final @NonNull String message) {
        super(message);
    }
}
