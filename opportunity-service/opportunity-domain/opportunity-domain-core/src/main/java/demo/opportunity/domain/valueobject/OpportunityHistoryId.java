package demo.opportunity.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record OpportunityHistoryId(UUID value) {
    public OpportunityHistoryId {
        Objects.requireNonNull(value);
    }
}
