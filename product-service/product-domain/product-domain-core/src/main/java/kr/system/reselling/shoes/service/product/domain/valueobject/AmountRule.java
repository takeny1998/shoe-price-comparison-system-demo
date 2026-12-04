package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.Money;

public interface AmountRule {

    @NonNull Money calculate(@NonNull Money base);
}
