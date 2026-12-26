package demo.market.application;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.application.ports.input.handler.query.UpdateQueryHandler;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.domain.entity.Update;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class UpdateQueryService implements UpdateQueryHandler {
    private final UpdateRepository updates;

    @Override
    public Optional<UpdateStatus> findStatus(final ReplacementId id) {
        return updates.findByReplacementId(id).map(Update::resolvedStatus);
    }
}
