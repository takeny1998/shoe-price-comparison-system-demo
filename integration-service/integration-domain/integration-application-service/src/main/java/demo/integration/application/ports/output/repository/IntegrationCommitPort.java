package demo.integration.application.ports.output.repository;

import demo.integration.application.ports.output.message.IntegrationOutbox.Payload;
import demo.integration.application.ports.output.repository.IntegrationRepository.SagaRow;

import java.util.Optional;

@FunctionalInterface
public interface IntegrationCommitPort {
    void commit(SagaRow saga, Optional<Payload> newObligation);
}
