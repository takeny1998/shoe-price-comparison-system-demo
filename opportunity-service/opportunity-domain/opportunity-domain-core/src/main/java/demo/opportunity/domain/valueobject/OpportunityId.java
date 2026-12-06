package demo.opportunity.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public final class OpportunityId extends BaseIdentifier<UUID> {
    public OpportunityId(final UUID value) {
        super(value);
    }
}
