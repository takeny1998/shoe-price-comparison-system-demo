package kr.system.reselling.shoes.service.integration.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public class IntegrationLineId extends BaseIdentifier<UUID> {
    public IntegrationLineId(@NonNull UUID id) {
        super(id);
    }
}
