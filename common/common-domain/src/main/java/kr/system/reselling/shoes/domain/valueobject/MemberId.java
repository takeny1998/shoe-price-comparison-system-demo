package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

import java.util.UUID;

public class MemberId extends BaseIdentifier<UUID> {

    public MemberId(final @NonNull UUID value) {
        super(value);
    }
}
