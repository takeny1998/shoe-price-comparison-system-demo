package demo.replacement.application;

import demo.replacement.application.mapper.ReplacementDataMapper;

import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.application.ports.input.service.ReplacementApplicationService;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ReplacementApplicationServiceImpl implements ReplacementApplicationService {
    private final ReplacementRepository replacements;
    private final ReplacementDataMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<ReplacementResult> findById(final ReplacementId id) {
        return replacements.findById(id).map(mapper::toFindResult);
    }

    @Override
    public Optional<ReplacementId> findByFlowId(final UUID flowId) {
        return replacements.findByFlowId(flowId);
    }
}
