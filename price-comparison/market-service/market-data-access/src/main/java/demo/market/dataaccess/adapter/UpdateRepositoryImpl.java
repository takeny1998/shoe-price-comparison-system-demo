package demo.market.dataaccess.adapter;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.dataaccess.entity.UpdateEntity;
import demo.market.dataaccess.mapper.UpdateDataAccessMapper;
import demo.market.domain.entity.Update;
import demo.market.domain.exception.MarketNotFoundException;
import demo.market.domain.valueobject.UpdateId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class UpdateRepositoryImpl implements UpdateRepository {
    private final MarketMemoryTransaction transaction;
    private final UpdateDataAccessMapper mapper;

    @Override
    public Optional<Update> findByReplacementId(final ReplacementId id) {
        return Optional.ofNullable(transaction.state().updates().get(id)).map(mapper::toDomain);
    }

    @Override
    public Update getById(final UpdateId id) {
        for (final UpdateEntity entity : transaction.state().updates().values()) {
            if (entity.id().equals(id)) {
                return mapper.toDomain(entity);
            }
        }
        throw new MarketNotFoundException("변경을 찾을 수 없습니다. 변경 ID=" + id);
    }

    @Override
    public Map<UpdateId, UpdateStatus> findStatusesByIds(final List<UpdateId> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        final Map<UpdateId, UpdateStatus> statuses = new HashMap<>();
        for (final UpdateEntity entity : transaction.state().updates().values()) {
            if (ids.contains(entity.id())) {
                statuses.put(entity.id(), entity.status());
            }
        }
        return statuses;
    }

    @Override
    public void save(final Update update) {
        transaction.writableState().updates().put(update.replacementId(), mapper.toEntity(update));
    }
}
