package demo.market.application.ports.input.handler.query;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import java.util.Optional;

public interface UpdateQueryHandler {
    Optional<UpdateStatus> findStatus(ReplacementId id);
}
