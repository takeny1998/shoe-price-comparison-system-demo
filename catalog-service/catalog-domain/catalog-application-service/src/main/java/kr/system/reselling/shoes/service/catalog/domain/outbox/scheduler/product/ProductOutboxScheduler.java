package kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.message.publisher.ProductReintegrationRequestPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


@Component
@RequiredArgsConstructor
@ConditionalOnBean(ProductReintegrationRequestPublisher.class)
public class ProductOutboxScheduler implements OutboxScheduler {

    private final ProductOutboxHelper outboxHelper;
    private final ProductReintegrationRequestPublisher publisher;

    @Override
    @Transactional
    @Scheduled(fixedRateString = "${catalog-service.product-outbox-fixed-rate:10000}",
            initialDelayString = "${catalog-service.product-outbox-initial-delay:10000}")
    public void processOutboxMessage() {
        outboxHelper.findAllByStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull ProductOutboxMessage message) {
        publisher.publish(message, outboxHelper::updateOutboxMessage);
    }
}
