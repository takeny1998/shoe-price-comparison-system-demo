package demo.integration.application;

import demo.integration.application.mapper.IntegrationDataMapper;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.input.service.IntegrationApplicationService;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class IntegrationApplicationServiceImpl implements IntegrationApplicationService {
    private final IntegrationRepository integrations;
    private final IntegrationDataMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<IntegrationResult> findById(final IntegrationId id) {
        return integrations.findById(id).map(mapper::toFindResult);
    }

    @Override
    public Optional<IntegrationId> findByFlowId(final UUID flowId) {
        return integrations.findByFlowId(flowId);
    }
}
