package kr.system.reselling.shoes.service.catalog.application.listener.spring;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener.ResolutionBindingsUpdated;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ResolutionGroupSpringEventListener {

    private final ResolutionGroupMessageListener resolutionGroupMessageListener;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT)
    public void onAdded(final ResolutionGroupMessageListener.@NonNull ResolutionBindingsAdded event) {
        resolutionGroupMessageListener.addBindings(event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUpdated(final @NonNull ResolutionBindingsUpdated event) {
        resolutionGroupMessageListener.updateBindings(event);
    }
}
