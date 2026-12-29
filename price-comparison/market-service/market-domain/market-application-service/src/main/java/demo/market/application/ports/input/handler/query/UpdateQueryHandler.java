package demo.market.application.ports.input.handler.query;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import java.util.Optional;

public interface UpdateQueryHandler {
    Optional<UpdateStatus> findStatus(@RequiredId ReplacementId id);
}
