package demo.integration.application;

import demo.common.domain.TradeType;
import demo.integration.application.ports.input.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Approval;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Contribution;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Payload;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Transmission;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;
import java.util.List;
import java.util.UUID;

public final class IntegrationDataMapper {
    public Integration toIntegration(final CreationRequest request) {
        final IntegrationLine line = new IntegrationLine(null, request.productId(), request.entryId(),
                request.tradeType() == TradeType.SELLING ? request.price() : null,
                request.tradeType() == TradeType.BUYING ? request.price() : null);
        return new Integration(null, request.productId(), request.observationId(), request.revision(),
                request.market(), request.tradeType(), line, request.observedAt(), request.validUntil(),
                null, null, List.of());
    }

    public Contribution toContribution(final Integration integration) {
        return new Contribution(integration.id(), integration.line().productId(), integration.observationId(),
                integration.revision(), integration.market(), integration.line().entryId(),
                integration.line().sellingPrice(), integration.line().buyingPrice(), integration.observedAt(),
                integration.createdAt(), integration.validUntil());
    }

    public Approval toApproval(final Integration integration) {
        return new Approval(integration.id(), integration.observationId(), integration.revision());
    }

    public Transmission toTransmission(final Saga saga, final Payload payload) {
        return new Transmission(UUID.randomUUID(), saga.sagaId(), saga.flowId(), payload);
    }
}
