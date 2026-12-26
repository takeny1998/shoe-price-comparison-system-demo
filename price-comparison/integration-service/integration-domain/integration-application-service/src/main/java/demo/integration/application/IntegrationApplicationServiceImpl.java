package demo.integration.application;

import demo.integration.application.mapper.IntegrationDataMapper;

import demo.common.domain.valueobject.ReplacementId;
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
    public Optional<IntegrationResult> findById(final ReplacementId id) {
        return integrations.findById(id).map(mapper::toFindResult);
    }

    @Override
    public Optional<ReplacementId> findByFlowId(final UUID flowId) {
        return integrations.findByFlowId(flowId);
    }
}
