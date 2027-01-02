package demo.market.dataaccess.adapter;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.dataaccess.mapper.UpdateDataAccessMapper;
import demo.market.dataaccess.repository.UpdateJpaRepository;
import demo.market.domain.entity.Update;
import demo.market.domain.exception.MarketNotFoundException;
import demo.market.domain.valueobject.PreviousUpdates;
import demo.market.domain.valueobject.UpdateId;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class UpdateRepositoryImpl implements UpdateRepository {
    private final UpdateJpaRepository repository;

    private final UpdateDataAccessMapper mapper;

    @Override
    public Optional<Update> findByReplacementId(final ReplacementId id) {
        return repository
                .findByReplacementId(id.value())
                .map(mapper::toDomain);
    }

    @Override
    public Optional<UpdateStatus> findStatusByReplacementId(final ReplacementId id) {
        return repository.findStatusByReplacementId(id.value());
    }

    @Override
    public Update getById(final UpdateId id) {
        return repository
                .findById(id.value())
                .map(mapper::toDomain)
                .orElseThrow(() -> new MarketNotFoundException("변경을 찾을 수 없습니다. 변경 ID=" + id));
    }

    @Override
    public PreviousUpdates getStatusesByIds(final List<UpdateId> ids) {
        if (ids.isEmpty()) {
            return new PreviousUpdates(Map.of());
        }

        final List<UUID> values = ids
                .stream()
                .map(UpdateId::value)
                .toList();
        final Map<UpdateId, UpdateStatus> statuses = new HashMap<>();
        for (final UpdateJpaRepository.StatusView row : repository.findStatusesByIds(values)) {
            statuses.put(new UpdateId(row.getId()), row.getStatus());
        }

        for (final UpdateId id : ids) {
            if (!statuses.containsKey(id)) {
                throw new MarketNotFoundException("이력의 선행 변경을 찾을 수 없습니다. 변경 ID=" + id);
            }
        }

        return new PreviousUpdates(statuses);
    }

    @Override
    public void save(final Update update) {
        repository.save(mapper.toEntity(update));
    }
}
