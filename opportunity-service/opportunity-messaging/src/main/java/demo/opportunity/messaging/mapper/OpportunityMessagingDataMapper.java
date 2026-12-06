package demo.opportunity.messaging.mapper;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.OpportunityMessages.ContributionResponse;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.opportunity.application.outbox.model.notification.NotificationEventPayload;
import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import java.util.UUID;

public final class OpportunityMessagingDataMapper {
    public demo.common.messaging.OpportunityMessages.ContributionResponse toContributionResponse(final demo.opportunity.application.outbox.model.integration.ContributionResponse response) {
        return new ContributionResponse(response.payload().integrationId().value(),
                response.payload().contributionId().value(), response.payload().status().name(), response.payload().failures());
    }

    public ProfitNotice toProfitNotice(final NotificationOutboxMessage message) {
        final NotificationEventPayload profit = message.payload();
        return new ProfitNotice(profit.profitId().value(), profit.entryId().value(),
                profit.buyingProductId().value(), profit.buyingObservationId().value(),
                profit.sellingProductId().value(), profit.sellingObservationId().value(),
                profit.buyingPrice().amount(), profit.sellingPrice().amount());
    }

    public OpportunityMessageListener.ReleaseRequest toReleaseRequest(final MessageEnvelope<OpportunityMessages.ReleaseRequest> message, final UUID sagaId) {
        return new OpportunityMessageListener.ReleaseRequest(
                message.flowId(), sagaId,
                new IntegrationId(message.payload().integrationId()));
    }
}
