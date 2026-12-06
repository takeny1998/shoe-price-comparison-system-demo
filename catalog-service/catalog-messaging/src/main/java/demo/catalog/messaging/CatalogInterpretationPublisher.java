package demo.catalog.messaging;

import demo.catalog.application.ports.input.CatalogApplicationService.CatalogEntryResult;
import demo.common.messaging.MemoryOutbox;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.CatalogInterpretation;
import java.util.function.Consumer;
import java.time.Instant;
import java.util.UUID;

public final class CatalogInterpretationPublisher {
    private final MemoryOutbox outbox;

    private final Consumer<MessageEnvelope<?>> publish;

    public CatalogInterpretationPublisher(final MemoryOutbox outbox, final Consumer<MessageEnvelope<?>> publish) {
        this.outbox = outbox;
        this.publish = publish;
    }

    public void queueInterpretation(final UUID flowId, final UUID productId, final UUID observationId,
                        final CatalogEntryResult resolved, final Instant changedAt) {
        final var payload = new CatalogInterpretation(productId, observationId, resolved.id().value(), changedAt);
        outbox.append(new MessageEnvelope<>(UUID.randomUUID(), flowId, null, payload));
    }

    public void publishPending() {
        for (final var message : outbox.pending()) {
            publish.accept(message);
            outbox.markPublished(message.messageId());
        }
    }
}
