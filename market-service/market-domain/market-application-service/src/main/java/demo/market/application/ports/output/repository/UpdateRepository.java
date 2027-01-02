package demo.market.application.ports.output.repository;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.entity.Update;
import demo.market.domain.valueobject.PreviousUpdates;
import demo.market.domain.valueobject.UpdateId;
import java.util.List;
import java.util.Optional;

public interface UpdateRepository {
    void save(Update update);

    Optional<Update> findByReplacementId(ReplacementId id);

    Optional<UpdateStatus> findStatusByReplacementId(ReplacementId id);

    Update getById(UpdateId id);

    // 요청한 모든 변경의 상태를 반환한다. 존재하지 않는 변경은 조회 실패로 처리한다.
    PreviousUpdates getStatusesByIds(List<UpdateId> ids);
}
