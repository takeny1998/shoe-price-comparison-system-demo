package demo.integration.messaging;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Approval;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Cancellation;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Contribution;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Release;
import java.util.function.Consumer;

public final class IntegrationOutboundAdapter {
    private final IntegrationWorkflowStore store;
    private final Consumer<MessageEnvelope<?>> publish;

    public IntegrationOutboundAdapter(final IntegrationWorkflowStore store, final Consumer<MessageEnvelope<?>> publish) {
        this.store = store;
        this.publish = publish;
    }

    public void publishPending() {
        for (final var message : store.pending()) {
            final Object payload = switch (message.payload()) {
                case Contribution request -> new OpportunityMessages.ContributionRequest(request.integrationId().value(),
                        request.productId().value(), request.observationId().value(), request.revision(),
                        request.market().marketCode(), request.market().marketProductCode(), request.entry().value(),
                        request.sellingPrice() == null ? null : request.sellingPrice().amount(),
                        request.buyingPrice() == null ? null : request.buyingPrice().amount(), request.observedAt(),
                        request.integratedAt(), request.validUntil());
                case Approval request -> new ProductMessages.ApprovalRequest(request.integrationId().value(),
                        request.observationId().value(), request.revision(), false);
                case Cancellation request -> new OpportunityMessages.CancellationRequest(request.integrationId().value());
                case Release request -> new OpportunityMessages.ReleaseRequest(request.integrationId().value());
            };
            publish.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId(), payload));
            store.markPublished(message.messageId());
        }
    }
}
