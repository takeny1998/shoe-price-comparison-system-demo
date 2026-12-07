package demo.product.dataaccess.adapter;

import demo.common.domain.valueobject.ObservationId;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.dataaccess.mapper.ObservationDataAccessMapper;
import demo.product.domain.entity.Observation;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ObservationRepositoryImpl implements ObservationRepository {
    private final ProductMemoryTransaction transaction;
    private final ObservationDataAccessMapper observationMapper = new ObservationDataAccessMapper();

    @Override
    public Optional<Observation> findById(final ObservationId id) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().observations().get(id)).map(observationMapper::toDomain);
        }
    }

    @Override
    public void save(final Observation observation) {
        synchronized (transaction) {
            transaction.state().observations().put(observation.id(), observationMapper.toSnapshot(observation));
        }
    }
}
