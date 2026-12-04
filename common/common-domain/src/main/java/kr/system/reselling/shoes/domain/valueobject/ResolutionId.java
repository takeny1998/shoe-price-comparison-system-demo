package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public class ResolutionId extends BaseIdentifier<UUID> {

    public ResolutionId(final @NonNull UUID value) {
        super(value);
    }
}
