package demo.opportunity.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse;
public interface ContributionResponseMessagePublisher {
    void publish(ContributionResponse response, BiConsumer<ContributionResponse, OutboxStatus> callback);
}
