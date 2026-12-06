package demo.integration.application;

import demo.integration.application.ports.output.IntegrationWorkflowStore.Approval;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Contribution;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Payload;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Transmission;
import demo.integration.domain.entity.Integration;
import java.util.UUID;

public final class IntegrationDataMapper {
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
