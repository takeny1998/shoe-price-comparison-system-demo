package demo.catalog.messaging;

import demo.catalog.application.ports.output.CatalogInterpretationStore;
import demo.catalog.application.ports.output.CatalogInterpretationStore.InterpretationRequest;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.CatalogInterpretation;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CatalogInterpretationPublisher {
    private final CatalogInterpretationStore store;
    private final Consumer<MessageEnvelope<?>> publish;

    public void publishPending() {
        for (final InterpretationRequest message : store.pendingInterpretations()) {
            final CatalogInterpretation payload = new CatalogInterpretation(message.productId().value(),
                    message.observationId().value(), message.target().value(), message.changedAt());
            publish.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), null, payload));
            store.markInterpretationPublished(message.messageId());
        }
    }
}
