package demo.product.dataaccess;

import demo.common.domain.ObservationId;
import demo.product.application.ports.output.ObservationRepository;
import demo.product.domain.entity.Observation;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class MemoryObservationRepository implements ObservationRepository {
    private final ObservationDataAccessMapper mapper = new ObservationDataAccessMapper();
    private final Map<ObservationId, ObservationSnapshot> snapshots = new HashMap<>();

    @Override
    public Optional<Observation> findById(final ObservationId id) {
        return Optional.ofNullable(snapshots.get(id)).map(mapper::toDomain);
    }

    @Override
    public void save(final Observation observation) {
        snapshots.put(observation.id(), mapper.toSnapshot(observation));
    }
}
