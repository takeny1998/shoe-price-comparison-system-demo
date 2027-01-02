package demo.market.application.outbox.scheduler.comparison;

import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.ports.output.repository.ComparisonOutboxRepository;
import demo.market.domain.exception.MarketNotFoundException;
import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RequiredArgsConstructor
@Component
public class ComparisonOutboxHelper {
    private final ComparisonOutboxRepository repository;

    @Transactional
    public void saveComparisonOutboxMessage(final UpdateId updateId) {
        repository.save(
                ComparisonOutboxMessage.builder()
                        .updateId(updateId)
                        .outboxStatus(OutboxStatus.STARTED)
                        .build());
    }

    @Transactional(readOnly = true)
    public ComparisonOutboxMessage getComparisonOutboxMessageByUpdateId(final UpdateId updateId) {
        return repository
                .findById(updateId)
                .orElseThrow(
                () -> new MarketNotFoundException("비교 실행 의무를 찾을 수 없습니다. 변경 ID=" + updateId));
    }

    @Transactional(readOnly = true)
    public List<ComparisonOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findByOutboxStatus(status);
    }

    @Transactional
    public void updateOutboxStatus(final ComparisonOutboxMessage message, final OutboxStatus status) {
        repository.save(message.withOutboxStatus(status));
    }

    @Transactional
    public void recordFailure(final UpdateId updateId) {
        final ComparisonOutboxMessage message = getComparisonOutboxMessageByUpdateId(updateId);
        if (message.outboxStatus() == OutboxStatus.STARTED) {
            updateOutboxStatus(message, OutboxStatus.FAILED);
        }
    }
}
