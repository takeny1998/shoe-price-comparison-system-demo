package demo.integration.application;

import demo.common.domain.TradeType;
import demo.integration.application.ports.input.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.IntegrationCreationOutbox.CreationResponse;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Approval;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Contribution;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Payload;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Transmission;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;
import demo.integration.domain.event.IntegrationCreatedEvent;
import java.util.Optional;
import java.util.UUID;

public final class IntegrationDataMapper {
    public Integration.Draft toIntegration(final CreationRequest request) {
        final IntegrationLine.Draft line = new IntegrationLine.Draft(request.productId(), request.entryId(),
                request.tradeType() == TradeType.SELLING ? Optional.of(request.price()) : Optional.empty(),
                request.tradeType() == TradeType.BUYING ? Optional.of(request.price()) : Optional.empty());
        return new Integration.Draft(request.productId(), request.observationId(), request.revision(), request.market(),
                request.tradeType(), line, request.observedAt(), request.validUntil());
    }

    public Contribution toContribution(final IntegrationCreatedEvent event) {
        final Integration integration = event.integration();
        return new Contribution(integration.id(), integration.line().productId(), integration.observationId(),
                integration.revision(), integration.market(), integration.line().entryId(),
                integration.line().sellingPrice(), integration.line().buyingPrice(), integration.observedAt(),
                integration.createdAt(), integration.validUntil());
    }

    public CreationResponse toCreationResponse(final UUID flowId, final IntegrationCreatedEvent event) {
        final Integration integration = event.integration();
        return new CreationResponse(UUID.randomUUID(), flowId, integration.id(), integration.observationId(),
                integration.revision(), integration.status(), event.createdAt());
    }

    public Approval toApproval(final Integration integration) {
        return new Approval(integration.id(), integration.observationId(), integration.revision());
    }

    public Transmission toTransmission(final Saga saga, final Payload payload) {
        return new Transmission(UUID.randomUUID(), saga.sagaId(), saga.flowId(), payload);
    }
}
