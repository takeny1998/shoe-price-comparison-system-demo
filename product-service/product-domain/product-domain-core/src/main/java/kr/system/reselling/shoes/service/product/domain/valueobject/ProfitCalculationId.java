package kr.system.reselling.shoes.service.product.domain.valueobject;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public final class ProfitCalculationId extends BaseIdentifier<UUID> {

    public ProfitCalculationId(final UUID value) {
        super(value);
    }
}
