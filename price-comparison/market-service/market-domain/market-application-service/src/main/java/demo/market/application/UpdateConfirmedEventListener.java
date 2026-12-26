package demo.market.application;

import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener.ComparisonRequest;
import demo.market.domain.event.UpdateConfirmedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@RequiredArgsConstructor
public final class UpdateConfirmedEventListener {
    private final ComparisonMessageListener comparisons;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onConfirmed(final UpdateConfirmedEvent event) {
        comparisons.compare(new ComparisonRequest(event.update().updateId()));
    }
}
