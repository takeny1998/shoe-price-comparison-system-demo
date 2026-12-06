package demo.common.domain.valueobject;

import java.util.UUID;

public final class ProductId extends BaseIdentifier<UUID> {
    public ProductId(final UUID value) {
        super(value);
    }
}
