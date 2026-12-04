package kr.system.reselling.shoes.service.catalog.domain.exception;

import org.jspecify.annotations.NonNull;

public class CatalogEntryDomainException
        extends CatalogDomainException {

    public CatalogEntryDomainException(
            final @NonNull String message) {
        super(message);
    }
}
