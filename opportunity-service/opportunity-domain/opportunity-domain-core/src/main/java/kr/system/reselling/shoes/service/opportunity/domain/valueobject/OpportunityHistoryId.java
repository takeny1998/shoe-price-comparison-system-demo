package kr.system.reselling.shoes.service.opportunity.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public class OpportunityHistoryId extends BaseIdentifier<UUID> {

    public OpportunityHistoryId(final @NonNull UUID value) {
        super(value);
    }
}
