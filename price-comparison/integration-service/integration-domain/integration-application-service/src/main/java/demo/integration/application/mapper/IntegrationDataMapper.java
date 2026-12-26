package demo.integration.application.mapper;

import demo.common.domain.valueobject.TradeType;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Approval;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Contribution;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Cancellation;
import demo.integration.application.outbox.model.observation.IntegrationCreatedPayload;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.input.service.IntegrationApplicationService.IntegrationResult;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;
import demo.integration.domain.event.IntegrationCreatedEvent;
import java.util.Optional;
import java.util.List;

public final class IntegrationDataMapper {
    public IntegrationResult toFindResult(final Integration integration) {
        return new IntegrationResult(integration.integrationId(), integration.status(), integration.failures());
    }

    public Integration toIntegration(final CreationRequest request) {
        final IntegrationLine line = IntegrationLine.builder()
                .productId(request.productId())
                .entryId(request.entryId())
                .sellingPrice(request.tradeType() == TradeType.SELLING ? Optional.of(request.price()) : Optional.empty())
                .buyingPrice(request.tradeType() == TradeType.BUYING ? Optional.of(request.price()) : Optional.empty())
                .build();
        return Integration.builder()
                .failures(List.of())
                .productId(request.productId())
                .observationId(request.observationId())
                .revision(request.revision())
                .marketCode(request.marketCode())
                .tradeType(request.tradeType())
                .line(line)
                .observedAt(request.observedAt())
                .validUntil(request.validUntil())
                .build();
    }

    public Contribution toContribution(final IntegrationCreatedEvent event) {
        final Integration integration = event.integration();
        return Contribution.builder()
                .integrationId(integration.integrationId())
                .productId(integration.line().productId())
                .observationId(integration.observationId())
                .revision(integration.revision())
                .marketCode(integration.marketCode())
                .entry(integration.line().entryId())
                .sellingPrice(integration.line().sellingPrice())
                .buyingPrice(integration.line().buyingPrice())
                .observedAt(integration.observedAt())
                .integratedAt(event.createdAt())
                .validUntil(integration.validUntil())
                .build();
    }

    public IntegrationCreatedPayload toCreationResponsePayload(final IntegrationCreatedEvent event) {
        final Integration integration = event.integration();
        return IntegrationCreatedPayload.builder()
                .integrationId(integration.integrationId())
                .observationId(integration.observationId())
                .revision(integration.revision())
                .status(integration.status())
                .createdAt(event.createdAt())
                .build();
    }

    public Cancellation toCancellation(final Integration integration) {
        return new Cancellation(integration.integrationId());
    }

    public Approval toApproval(final Integration integration) {
        return Approval.builder()
                .integrationId(integration.integrationId())
                .observationId(integration.observationId())
                .revision(integration.revision())
                .build();
    }

}
