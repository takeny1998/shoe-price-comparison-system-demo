package kr.system.reselling.shoes.service.product.domain.exception;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.exception.DomainException;

public class ProductDomainException extends DomainException {

    public ProductDomainException(@NonNull String message) {
        super(message);
    }

    public ProductDomainException(@NonNull String message, @NonNull Throwable cause) {
        super(message, cause);
    }
}
