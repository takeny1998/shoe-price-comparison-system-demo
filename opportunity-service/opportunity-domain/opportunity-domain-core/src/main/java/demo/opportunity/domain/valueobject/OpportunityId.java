package demo.opportunity.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record OpportunityId(UUID value) {
    public OpportunityId {
        Objects.requireNonNull(value);
    }
}
