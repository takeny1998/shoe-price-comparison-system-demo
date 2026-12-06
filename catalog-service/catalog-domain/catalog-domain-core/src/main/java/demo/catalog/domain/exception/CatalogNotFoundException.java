package demo.catalog.domain.exception;

public class CatalogNotFoundException extends CatalogDomainException {
    public CatalogNotFoundException(final String message) {
        super(message);
    }

    public CatalogNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
