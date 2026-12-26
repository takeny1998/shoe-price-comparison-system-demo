package demo.market.application.outbox.model.replacement;

import demo.common.domain.valueobject.UpdateStatus;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

@Builder
public record UpdateResponseEventPayload(UUID replacementId, @Nullable UUID updateId,
                                         UpdateStatus status, List<String> failures) {
    public UpdateResponseEventPayload {
        failures = List.copyOf(failures);
    }
}
