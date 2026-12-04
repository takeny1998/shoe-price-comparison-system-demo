package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

import java.util.UUID;

public class IntegrationId extends BaseIdentifier<UUID> {

    public IntegrationId(@NonNull UUID id) {
        super(id);
    }
}
