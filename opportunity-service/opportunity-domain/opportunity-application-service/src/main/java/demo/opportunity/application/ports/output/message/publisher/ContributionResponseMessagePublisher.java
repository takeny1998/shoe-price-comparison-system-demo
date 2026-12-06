package demo.opportunity.application.ports.output.message.publisher;

public interface ContributionResponseMessagePublisher {
    void publish(demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse response);
}
