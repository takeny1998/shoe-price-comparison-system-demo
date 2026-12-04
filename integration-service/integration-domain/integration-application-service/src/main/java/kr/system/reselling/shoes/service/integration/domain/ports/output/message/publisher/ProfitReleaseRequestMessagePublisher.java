package kr.system.reselling.shoes.service.integration.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.function.BiConsumer;

public interface ProfitReleaseRequestMessagePublisher {

    void publish(@NonNull ObservationOutboxMessage message,
                 @NonNull BiConsumer<ObservationOutboxMessage, OutboxStatus> outboxCallback);
}
