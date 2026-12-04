package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.catalog;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.CatalogOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ResolutionCreatedMessagePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(ResolutionCreatedMessagePublisher.class)
public class CatalogOutboxScheduler implements OutboxScheduler {

    private final CatalogOutboxHelper outboxHelper;
    private final ResolutionCreatedMessagePublisher publisher;

    @Override
    @Transactional
    @Scheduled(fixedRateString = "${product-service.resolution-created-outbox-fixed-rate:10000}",
            initialDelayString = "${product-service.resolution-created-outbox-initial-delay:10000}")
    public void processOutboxMessage() {
        outboxHelper.findAllByStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull CatalogOutboxMessage message) {
        publisher.publish(message, outboxHelper::updateOutboxMessage);
    }
}
