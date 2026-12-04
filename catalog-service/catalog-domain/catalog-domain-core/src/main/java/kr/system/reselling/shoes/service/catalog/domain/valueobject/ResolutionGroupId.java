package kr.system.reselling.shoes.service.catalog.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public class ResolutionGroupId extends BaseIdentifier<UUID> {

    public ResolutionGroupId(final @NonNull UUID value) {
        super(value);
    }
}
