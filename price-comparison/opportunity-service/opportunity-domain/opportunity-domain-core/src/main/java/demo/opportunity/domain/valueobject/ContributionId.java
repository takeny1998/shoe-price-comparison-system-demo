package demo.opportunity.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public final class ContributionId extends BaseIdentifier<UUID> {
    public ContributionId(final UUID value) {
        super(value);
    }
}
