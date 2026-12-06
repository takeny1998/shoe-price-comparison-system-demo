package demo.opportunity.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public final class ProfitId extends BaseIdentifier<UUID> {
    public ProfitId(final UUID value) {
        super(value);
    }
}
