package demo.member.application.ports.output.message.publisher;

import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;

public interface OpportunityResponseMessagePublisher {
    void publish(Receipt receipt);
}
