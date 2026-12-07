package demo.integration.dataaccess.adapter;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.dataaccess.mapper.IntegrationDataAccessMapper;
import demo.integration.domain.entity.Integration;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationRepositoryImpl implements IntegrationRepository {
    private final IntegrationMemoryTransaction transaction;
    private final IntegrationDataAccessMapper mapper = new IntegrationDataAccessMapper();

    @Override
    public void saveCreated(final Integration integration, final UUID flowId) {
        synchronized (transaction) {
            save(integration);
            transaction.state().flowIds().put(flowId, integration.id());
        }
    }

    @Override
    public void save(final Integration integration) {
        synchronized (transaction) {
            transaction.state().integrations().put(integration.id(), mapper.toSnapshot(integration));
        }
    }

    @Override
    public Optional<Integration> findById(final IntegrationId id) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().integrations().get(id)).map(mapper::toDomain);
        }
    }

    @Override
    public Optional<IntegrationId> findByFlowId(final UUID flowId) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().flowIds().get(flowId));
        }
    }
}
