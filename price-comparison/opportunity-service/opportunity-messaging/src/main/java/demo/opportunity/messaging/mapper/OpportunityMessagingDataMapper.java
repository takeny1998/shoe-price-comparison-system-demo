package demo.opportunity.messaging.mapper;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.OpportunityMessages.ContributionResponse;
import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import java.util.UUID;

public final class OpportunityMessagingDataMapper {
    public demo.common.messaging.OpportunityMessages.ContributionResponse toContributionResponse(final IntegrationOutboxMessage response) {
        return ContributionResponse.builder()
                .integrationId(response.payload().integrationId().value())
                .contributionId(response.payload().contributionId().value())
                .status(response.payload().status().name())
                .failures(response.payload().failures())
                .build();
    }

    public OpportunityMessageListener.ReleaseRequest toReleaseRequest(final MessageEnvelope<OpportunityMessages.ReleaseRequest> message, final UUID sagaId) {
        return OpportunityMessageListener.ReleaseRequest.builder()
                .flowId(message.flowId())
                .sagaId(sagaId)
                .integrationId(new ReplacementId(message.payload().integrationId()))
                .build();
    }
}
