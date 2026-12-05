package demo.opportunity.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record ContributionId(UUID value) {
    public ContributionId {
        Objects.requireNonNull(value);
    }
}
