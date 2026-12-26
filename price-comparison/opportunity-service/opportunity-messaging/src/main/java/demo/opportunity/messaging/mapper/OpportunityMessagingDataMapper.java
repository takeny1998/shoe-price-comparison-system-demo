package demo.opportunity.messaging.mapper;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.OpportunityMessages.ContributionResponse;
import demo.opportunity.application.outbox.model.replacement.UpdateResponseEventPayload;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import java.util.UUID;

public final class OpportunityMessagingDataMapper {
    public demo.common.messaging.OpportunityMessages.ContributionResponse toContributionResponse(final UpdateResponseEventPayload payload) {
        return ContributionResponse.builder()
                .replacementId(payload.replacementId())
                .updateId(payload.updateId())
                .status(payload.status().name())
                .failures(payload.failures())
                .build();
    }

    public OpportunityMessageListener.ReleaseRequest toReleaseRequest(final MessageEnvelope<OpportunityMessages.ReleaseRequest> message, final UUID sagaId) {
        return OpportunityMessageListener.ReleaseRequest.builder()
                .flowId(message.flowId())
                .sagaId(sagaId)
                .integrationId(new ReplacementId(message.payload().replacementId()))
                .build();
    }
}
