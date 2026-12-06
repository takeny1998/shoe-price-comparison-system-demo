package demo.opportunity.messaging;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages.ContributionResponse;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.opportunity.application.ports.output.ContributionResponseOutbox;
import demo.opportunity.application.ports.output.ProfitNotificationOutbox;
import demo.opportunity.application.ports.output.ProfitNotificationOutbox.NotificationOutboxMessage;
import demo.opportunity.domain.entity.Profit;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityOutboundAdapter {
    private final ContributionResponseOutbox contributions;
    private final ProfitNotificationOutbox releases;
    private final Consumer<MessageEnvelope<?>> publish;

    public void publishPending() {
        for (final demo.opportunity.application.ports.output.ContributionResponseOutbox.ContributionResponse response : contributions.pendingResponses()) {
            final demo.common.messaging.OpportunityMessages.ContributionResponse payload = new ContributionResponse(response.integrationId().value(),
                    response.contributionId().value(), response.status().name(), response.failures());
            publish.accept(new MessageEnvelope<>(response.messageId(), response.flowId(), response.sagaId(), payload));
            contributions.markResponsePublished(response);
        }
        for (final NotificationOutboxMessage message : releases.pendingNotices()) {
            final Profit profit = message.profit();
            final ProfitNotice payload = new ProfitNotice(profit.id().value(), profit.entryId().value(),
                    profit.buyingProductId().value(), profit.buyingObservationId().value(),
                    profit.sellingProductId().value(), profit.sellingObservationId().value(),
                    profit.buyingPrice().amount(), profit.sellingPrice().amount());
            publish.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId(), payload));
            releases.markNoticePublished(message.messageId());
        }
    }
}
