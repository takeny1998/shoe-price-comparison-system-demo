package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.ports.output.repository.ObservationOutboxRepository.CreationResponse;

public interface IntegrationCreateResponseMessagePublisher {
    void publish(CreationResponse response);
}
