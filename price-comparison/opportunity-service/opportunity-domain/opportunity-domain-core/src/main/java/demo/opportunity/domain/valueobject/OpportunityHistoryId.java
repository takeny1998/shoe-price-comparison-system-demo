package demo.opportunity.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public final class OpportunityHistoryId extends BaseIdentifier<UUID> {
    public OpportunityHistoryId(final UUID value) {
        super(value);
    }
}
