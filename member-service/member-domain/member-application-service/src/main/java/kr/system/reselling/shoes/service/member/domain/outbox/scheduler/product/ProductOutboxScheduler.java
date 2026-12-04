package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.product;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.ports.output.message.publisher.ProfitCalculationRequestMessagePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(ProfitCalculationRequestMessagePublisher.class)
public class ProductOutboxScheduler implements OutboxScheduler {
    private final ProductOutboxHelper helper;
    private final ProfitCalculationRequestMessagePublisher publisher;

    @Override
    @Scheduled(fixedDelayString = "${member-service.delivery-outbox-scheduler-fixed-rate:10000}",
            initialDelayString = "${member-service.delivery-outbox-scheduler-initial-delay:10000}")
    public void processOutboxMessage() {
        helper.getByOutboxStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull ProductOutboxMessage message) {
        publisher.publish(message, helper::updateOutboxMessage);
    }
}
