package demo.collection.domain.exception;

import demo.common.domain.exception.DomainException;

public class CollectionDomainException extends DomainException {
    public CollectionDomainException(final String message) {
        super(message);
    }
}
