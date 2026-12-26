package demo.market.application.ports.input.handler.query;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import jakarta.validation.constraints.NotNull;
import java.util.Optional;

public interface UpdateQueryHandler {
    Optional<UpdateStatus> findStatus(@NotNull ReplacementId id);
}
