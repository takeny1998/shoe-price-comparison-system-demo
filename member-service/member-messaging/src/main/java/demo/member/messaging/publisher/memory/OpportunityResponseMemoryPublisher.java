package demo.member.messaging.publisher.memory;

import demo.member.application.ports.output.message.publisher.OpportunityResponseMessagePublisher;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityResponseMemoryPublisher implements OpportunityResponseMessagePublisher {
    private final Consumer<Receipt> transport;

    @Override
    public void publish(final Receipt receipt) {
        transport.accept(receipt);
    }
}
