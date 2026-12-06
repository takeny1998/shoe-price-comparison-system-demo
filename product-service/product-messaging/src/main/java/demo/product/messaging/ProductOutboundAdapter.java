package demo.product.messaging;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.product.application.ports.output.ProductOutbox;
import demo.product.application.ports.output.ProductOutbox.ApprovalResponse;
import demo.product.application.ports.output.ProductOutbox.IntegrationRequest;
import demo.product.application.ports.output.ProductOutbox.ProfitResponse;
import java.util.function.Consumer;

public final class ProductOutboundAdapter {
    private final ProductOutbox outbox;
    private final Consumer<MessageEnvelope<?>> publish;

    public ProductOutboundAdapter(final ProductOutbox outbox, final Consumer<MessageEnvelope<?>> publish) {
        this.outbox = outbox;
        this.publish = publish;
    }

    public void publishPending() {
        for (final var message : outbox.pending()) {
            final Object payload = switch (message.payload()) {
                case IntegrationRequest request -> new ProductMessages.IntegrationCreation(
                        request.productId().value(), request.observationId().value(), request.revision(),
                        request.catalogEntryId().value(), request.market().marketCode(), request.market().marketProductCode(),
                        request.tradeType().name(), request.price().amount(), request.observedAt(),
                        request.integratedAt(), request.validUntil());
                case ApprovalResponse response -> new ProductMessages.ApprovalResponse(response.integrationId().value(),
                        response.status().name(), response.cancellation(), response.failures());
                case ProfitResponse response -> new ProductMessages.ProfitCalculationResponse(response.profitId(),
                        response.memberId().value(), response.profit() == null ? null : response.profit().amount(),
                        response.failures());
            };
            publish.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId(), payload));
            outbox.markPublished(message.messageId());
        }
    }
}
