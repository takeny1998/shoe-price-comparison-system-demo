package demo.opportunity.messaging.mapper;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.OpportunityMessages.ContributionResponse;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;
import demo.opportunity.domain.entity.Profit;
import java.util.UUID;

public final class OpportunityMessagingDataMapper {
    public demo.common.messaging.OpportunityMessages.ContributionResponse toContributionResponse(final demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse response) {
        return new ContributionResponse(response.integrationId().value(),
                response.contributionId().value(), response.status().name(), response.failures());
    }

    public ProfitNotice toProfitNotice(final NotificationOutboxMessage message) {
        final Profit profit = message.profit();
        return new ProfitNotice(profit.id().value(), profit.entryId().value(),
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
