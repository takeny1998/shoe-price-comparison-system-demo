package demo.integration.messaging;

import demo.integration.application.ports.output.repository.IntegrationCreationOutboxRepository;
import demo.integration.application.ports.output.repository.IntegrationCreationOutboxRepository.CreationResponse;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationCreateResponsePublisher {
    private final IntegrationCreationOutboxRepository outbox;
    private final Consumer<CreationResponseMessage> publish;

    public void publishPending() {
        for (final CreationResponse response : outbox.pendingCreationResponses()) {
            publish.accept(new CreationResponseMessage(response.messageId(), response.flowId(), response.integrationId().value(),
                    response.observationId().value(), response.revision(), response.status().name(), response.createdAt()));
            outbox.markCreationResponsePublished(response.messageId());
        }
    }

    public record CreationResponseMessage(UUID messageId, UUID flowId, UUID integrationId, UUID observationId,
                                          long revision, String status, Instant createdAt) {}
}
