package demo.opportunity.application.ports.output.message.publisher;

import demo.opportunity.application.outbox.model.integration.ContributionResponse;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ContributionResponseMessagePublisher {
    void publish(ContributionResponse response, BiConsumer<ContributionResponse, OutboxStatus> callback);
}
