package demo.member.application.outbox.scheduler.product;

import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import demo.outbox.OutboxStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxHelper {
    private final ProductOutboxRepository repository;

    public List<CalculationRequest> findByOutboxStatus(final OutboxStatus status) {
        return repository.findCalculationsByOutboxStatus(status);
    }

    public void updateOutboxMessage(final CalculationRequest message, final OutboxStatus status) {
        repository.updateCalculationStatus(message.messageId(), status);
    }
}
