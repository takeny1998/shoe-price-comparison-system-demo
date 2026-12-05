package demo.opportunity.messaging;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages.ContributionResponse;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.opportunity.application.ports.output.ContributionCommitPort;
import demo.opportunity.application.ports.output.ReleaseRepository;
import java.util.function.Consumer;

public final class OpportunityOutboundAdapter {
    private final ContributionCommitPort contributions;
    private final ReleaseRepository releases;
    private final Consumer<MessageEnvelope<?>> publish;

    public OpportunityOutboundAdapter(final ContributionCommitPort contributions,
                                      final ReleaseRepository releases, final Consumer<MessageEnvelope<?>> publish) {
        this.contributions = contributions;
        this.releases = releases;
        this.publish = publish;
    }

    public void publishPending() {
        for (final var response : contributions.pendingResponses()) {
            final var payload = new ContributionResponse(response.integrationId().value(),
                    response.contributionId().value(), response.status().name(), response.failures());
            publish.accept(new MessageEnvelope<>(response.messageId(), response.flowId(), response.sagaId(), payload));
            contributions.markResponsePublished(response);
        }
        for (final var message : releases.pendingNotices()) {
            final var profit = message.profit();
            final var payload = new ProfitNotice(profit.id().value(), profit.entryId().value(),
                    profit.buyingProductId().value(), profit.buyingObservationId().value(),
                    profit.sellingProductId().value(), profit.sellingObservationId().value(),
                    profit.buyingPrice().amount(), profit.sellingPrice().amount());
            publish.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId(), payload));
            releases.markNoticePublished(message.messageId());
        }
    }
}
