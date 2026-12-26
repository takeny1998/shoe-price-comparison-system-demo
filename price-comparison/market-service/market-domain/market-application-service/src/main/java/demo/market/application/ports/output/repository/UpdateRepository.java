package demo.market.application.ports.output.repository;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.entity.Update;
import demo.market.domain.valueobject.UpdateId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface UpdateRepository {
    void save(Update update);

    Optional<Update> findByReplacementId(ReplacementId id);

    Update getById(UpdateId id);

    Map<UpdateId, UpdateStatus> findStatusesByIds(List<UpdateId> ids);
}
