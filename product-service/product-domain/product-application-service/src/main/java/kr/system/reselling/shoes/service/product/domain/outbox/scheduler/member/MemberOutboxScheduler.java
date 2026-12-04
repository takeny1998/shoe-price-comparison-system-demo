package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.member;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.saga.integration.SagaConstants;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductProfitCalculationResponseMessagePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(ProductProfitCalculationResponseMessagePublisher.class)
public class MemberOutboxScheduler implements OutboxScheduler {

    private final MemberOutboxHelper memberOutboxHelper;
    private final ProductProfitCalculationResponseMessagePublisher responsePublisher;

    @Override
    @Transactional
    @Scheduled(
            fixedRateString = "${product-service.outbox-scheduler-fixed-rate:10000}",
            initialDelayString = "${product-service.outbox-scheduler-initial-delay:10000}")
    public void processOutboxMessage() {
        memberOutboxHelper.getByTypeAndOutboxStatus(
                        SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME,
                        OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull MemberOutboxMessage message) {
        responsePublisher.publish(message, memberOutboxHelper::updateOutboxMessage);
    }
}
