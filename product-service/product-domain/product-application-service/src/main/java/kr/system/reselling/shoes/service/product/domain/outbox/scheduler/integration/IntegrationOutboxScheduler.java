package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.IntegrationRequestMessagePublisher;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductApprovalResponseMessagePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(ProductApprovalResponseMessagePublisher.class)
public class IntegrationOutboxScheduler implements OutboxScheduler {

    private final IntegrationOutboxHelper outboxHelper;

    private final IntegrationRequestMessagePublisher requestPublisher;

    private final ProductApprovalResponseMessagePublisher approvalResponsePublisher;

    @Override
    @Transactional
    @Scheduled(fixedRateString = "${catalog-service.outbox-scheduler-fixed-rate:10000}", initialDelayString = "${catalog-service.outbox-scheduler-initial-delay:10000}")
    public void processOutboxMessage() {
        outboxHelper.getRequestOutboxMessageByOutboxStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publishRequestMessage));

        outboxHelper.getApprovalResponseOutboxMessageByOutboxStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publishApprovalResponseMessage));
    }

    private void publishRequestMessage(final @NonNull IntegrationOutboxMessage message) {
        requestPublisher.publish(message, outboxHelper::updateOutboxMessage);
    }

    private void publishApprovalResponseMessage(final @NonNull IntegrationOutboxMessage message) {
        approvalResponsePublisher.publish(message, outboxHelper::updateOutboxMessage);
    }


}
