package demo.opportunity.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record ProfitId(UUID value) {
    public ProfitId {
        Objects.requireNonNull(value);
    }
}
