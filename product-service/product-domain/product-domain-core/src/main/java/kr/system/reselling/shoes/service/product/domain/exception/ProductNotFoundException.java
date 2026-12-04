package kr.system.reselling.shoes.service.product.domain.exception;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.exception.DomainException;

public class ProductNotFoundException extends DomainException {

    public ProductNotFoundException(@NonNull String message) {
        super(message);
    }

    public ProductNotFoundException(@NonNull String message, @NonNull Throwable cause) {
        super(message, cause);
    }
}
