package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.collection;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductCreationResponseMessagePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(ProductCreationResponseMessagePublisher.class)
public class CollectionOutboxScheduler implements OutboxScheduler {

    private final CollectionOutboxHelper collectionOutboxHelper;

    private final ProductCreationResponseMessagePublisher responseMessagePublisher;

    @Override
    @Transactional
    @Scheduled(
            fixedRateString = "${product-service.outbox-scheduler-fixed-rate:10000}",
            initialDelayString = "${product-service.outbox-scheduler-initial-delay:10000}"
    )
    public void processOutboxMessage() {
        collectionOutboxHelper.getCollectionMessageByOutboxStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull CollectionOutboxMessage message) {
        responseMessagePublisher.publish(message, collectionOutboxHelper::updateOutboxMessage);
    }
}
