package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public class IntegrationAcceptanceId extends BaseIdentifier<UUID> {

    public IntegrationAcceptanceId(@NonNull UUID value) {
        super(value);
    }
}
