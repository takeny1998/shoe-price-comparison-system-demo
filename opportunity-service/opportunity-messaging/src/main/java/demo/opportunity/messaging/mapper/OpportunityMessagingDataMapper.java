package demo.opportunity.messaging.mapper;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.OpportunityMessages.ContributionResponse;
import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.opportunity.application.outbox.model.notification.NotificationEventPayload;
import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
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

    public ProfitNotice toProfitNotice(final NotificationOutboxMessage message) {
        final NotificationEventPayload profit = message.payload();
        return ProfitNotice.builder()
                .profitId(profit.profitId().value())
                .entryId(profit.entryId().value())
                .buyingProductId(profit.buyingProductId().value())
                .buyingObservationId(profit.buyingObservationId().value())
                .sellingProductId(profit.sellingProductId().value())
                .sellingObservationId(profit.sellingObservationId().value())
                .buyingPrice(profit.buyingPrice().amount())
                .sellingPrice(profit.sellingPrice().amount())
                .build();
    }

    public OpportunityMessageListener.ReleaseRequest toReleaseRequest(final MessageEnvelope<OpportunityMessages.ReleaseRequest> message, final UUID sagaId) {
        return OpportunityMessageListener.ReleaseRequest.builder()
                .flowId(message.flowId())
                .sagaId(sagaId)
                .integrationId(new IntegrationId(message.payload().integrationId()))
                .build();
    }
}
