package demo.collection.domain.exception;

import demo.common.domain.exception.DomainException;

public class CollectionNotFoundException extends DomainException {
    public CollectionNotFoundException(final String message) {
        super(message);
    }
}
