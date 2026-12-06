package demo.integration.messaging;

import demo.common.domain.valueobject.Money;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Approval;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Cancellation;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Contribution;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Release;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboundAdapter {
    private final IntegrationOutboxDispatchRepository store;
    private final Consumer<MessageEnvelope<?>> publish;

    public void publishPending() {
        for (final Transmission message : store.pending()) {
            final Object payload = switch (message.payload()) {
                case Contribution request -> new OpportunityMessages.ContributionRequest(request.integrationId().value(),
                        request.productId().value(), request.observationId().value(), request.revision(),
                        request.market().marketCode(), request.market().marketProductCode(), request.entry().value(),
                        request.sellingPrice().map(Money::amount).orElse(null),
                        request.buyingPrice().map(Money::amount).orElse(null), request.observedAt(),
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
