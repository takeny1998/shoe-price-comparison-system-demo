package kr.system.reselling.shoes.service.product.domain.exception;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.exception.DomainException;

public class ProfitCalculationNotFoundException extends DomainException {

    public ProfitCalculationNotFoundException(final @NonNull String message) {
        super(message);
    }
}
