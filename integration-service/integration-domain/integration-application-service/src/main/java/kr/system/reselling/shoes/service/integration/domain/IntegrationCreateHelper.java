package kr.system.reselling.shoes.service.integration.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.entity.IntegrationLine;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCreatedEvent;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationDomainException;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener;
import kr.system.reselling.shoes.service.integration.domain.ports.input.service.IntegrationApplicationService;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.domain.valueobject.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IntegrationCreateHelper {

    private final IntegrationRepository integrationRepository;

    private final IntegrationDomainService integrationDomainService;

    private final IntegrationDataMapper integrationDataMapper;

    private final IntegrationContributionOutboxHelper contributionOutboxHelper;

    @Transactional
    public @NonNull IntegrationCreatedEvent createIntegration(
            final IntegrationMessageListener.@NonNull CreationRequest request) {
        final Integration integration = integrationDataMapper.toIntegration(request);
        return createIntegration(integration);
    }

    @Transactional
    public @NonNull IntegrationCreatedEvent createIntegration(
            final IntegrationApplicationService.@NonNull CreateCommand command,
            final @NonNull UUID trackingId) {
        final Integration integration = integrationDataMapper.toIntegration(
                command,
                new TrackingId(trackingId));
        return createIntegration(integration);
    }

    private @NonNull IntegrationCreatedEvent createIntegration(final @NonNull Integration integration) {
        for (final IntegrationLine line : integration.getLines()) {
            if (line.getMaxSellingPrice() == null && line.getMinBuyingPrice() == null) {
                throw new IntegrationDomainException(
                        IntegrationDomainException.missingPriceMessage(line));
            }
            if (Money.isLessOrEqualToZero(line.getMaxSellingPrice())
                    || Money.isLessOrEqualToZero(line.getMinBuyingPrice())) {
                throw new IntegrationDomainException(
                        IntegrationDomainException.nonPositivePriceMessage(line));
            }
        }
        final IntegrationCreatedEvent createdEvent = integrationDomainService.createIntegration(integration);

        integrationRepository.save(integration);

        final UUID sagaId = UUID.randomUUID();
        contributionOutboxHelper.saveContributionOutboxMessage(
                integrationDataMapper.toContributionEventPayload(createdEvent),
                IntegrationStatus.PENDING,
                SagaStatus.STARTED,
                OutboxStatus.STARTED,
                sagaId);

        return createdEvent;
    }
}
