package demo.catalog.domain.exception;

public class CatalogEntryDomainException extends CatalogDomainException {
    public CatalogEntryDomainException(final String message) {
        super(message);
    }

    public CatalogEntryDomainException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
