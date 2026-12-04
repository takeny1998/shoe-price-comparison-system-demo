package kr.system.reselling.shoes.service.integration.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCreatedEvent;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationNotFoundException;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.service.IntegrationApplicationService;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class IntegrationApplicationServiceImpl implements IntegrationApplicationService {

    private final IntegrationDataMapper integrationDataMapper;

    private final IntegrationCreateHelper integrationCreateHelper;

    private final IntegrationRepository integrationRepository;

    @Override
    @Transactional
    public @NonNull CreateResult createIntegration(final @NonNull CreateCommand command) {
        final UUID trackingId = UUID.randomUUID();
        final IntegrationCreatedEvent createdEvent = integrationCreateHelper.createIntegration(
                command,
                trackingId);
        return integrationDataMapper.toCreateResult(createdEvent);
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull IntegrationFindResult findById(final @NonNull UUID integrationId) {
        final Integration integration = integrationRepository.findById(new IntegrationId(integrationId))
                .orElseThrow(() -> new IntegrationNotFoundException(
                        "Integration not found: %s".formatted(integrationId)));
        return integrationDataMapper.toFindResult(integration);
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull IntegrationTrackingResult findByTrackingId(final @NonNull UUID trackingId) {
        final TrackingId id = new TrackingId(trackingId);
        final Integration integration = integrationRepository.findByTrackingId(id)
                .orElseThrow(() -> new IntegrationNotFoundException(
                        "Integration tracking result not found: %s".formatted(trackingId)));
        return new IntegrationTrackingResult(trackingId, integrationDataMapper.toFindResult(integration));
    }
}
