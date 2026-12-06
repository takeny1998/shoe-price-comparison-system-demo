package demo.product.messaging;

import demo.common.domain.Money;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.product.application.ports.output.ProductOutbox;
import demo.product.application.ports.output.ProductOutbox.ApprovalResponse;
import demo.product.application.ports.output.ProductOutbox.IntegrationRequest;
import demo.product.application.ports.output.ProductOutbox.ProfitResponse;
import demo.product.application.ports.output.ProductOutbox.Transmission;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboundAdapter {
    private final ProductOutbox outbox;
    private final Consumer<MessageEnvelope<?>> publish;

    public void publishPending() {
        for (final Transmission message : outbox.pending()) {
            final Object payload = switch (message.payload()) {
                case IntegrationRequest request -> new ProductMessages.IntegrationCreation(
                        request.productId().value(), request.observationId().value(), request.revision(),
                        request.catalogEntryId().value(), request.market().marketCode(), request.market().marketProductCode(),
                        request.tradeType().name(), request.price().amount(), request.observedAt(),
                        request.integratedAt(), request.validUntil());
                case ApprovalResponse response -> new ProductMessages.ApprovalResponse(response.integrationId().value(),
                        response.status().name(), response.cancellation(), response.failures());
                case ProfitResponse response -> new ProductMessages.ProfitCalculationResponse(response.profitId(),
                        response.memberId().value(), response.status(), response.profit().map(Money::amount).orElse(null),
                        response.failures());
            };
            publish.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId().orElse(null), payload));
            outbox.markPublished(message.messageId());
        }
    }
}
