package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

import java.util.UUID;

public class ProductId extends BaseIdentifier<UUID> {
    public ProductId(@NonNull UUID id) {
        super(id);
    }
}
