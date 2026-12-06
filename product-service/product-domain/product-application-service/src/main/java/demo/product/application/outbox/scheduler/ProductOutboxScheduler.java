package demo.product.application.outbox.scheduler;

import demo.outbox.OutboxStatus;
import demo.outbox.OutboxScheduler;
import demo.product.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.product.application.outbox.scheduler.member.MemberOutboxHelper;
import demo.product.application.ports.output.message.publisher.IntegrationRequestMessagePublisher;
import demo.product.application.ports.output.message.publisher.ProductApprovalResponseMessagePublisher;
import demo.product.application.ports.output.message.publisher.ProductProfitCalculationResponseMessagePublisher;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ApprovalResponse;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.IntegrationRequest;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ProfitResponse;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxScheduler implements OutboxScheduler {
    private final ProductOutboxDispatchRepository outbox;
    private final IntegrationRequestMessagePublisher integrationRequests;
    private final ProductApprovalResponseMessagePublisher approvals;
    private final ProductProfitCalculationResponseMessagePublisher profits;

    private final IntegrationOutboxHelper integrationOutbox;
    private final MemberOutboxHelper memberOutbox;

    @Override
    public void processOutboxMessage() {
        for (final Transmission<?> message : outbox.findByOutboxStatus(OutboxStatus.STARTED)) {
            switch (message.payload()) {
                case IntegrationRequest payload -> integrationRequests.publish(message.withPayload(payload), integrationOutbox::updateOutboxMessage);
                case ApprovalResponse payload -> approvals.publish(message.withPayload(payload), integrationOutbox::updateOutboxMessage);
                case ProfitResponse payload -> profits.publish(message.withPayload(payload), memberOutbox::updateOutboxMessage);
            }
        }
    }
}
