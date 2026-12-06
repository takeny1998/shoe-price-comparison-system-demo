package demo.product.application.outbox.scheduler;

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
public final class ProductOutboxScheduler {
    private final ProductOutboxDispatchRepository outbox;
    private final IntegrationRequestMessagePublisher integrationRequests;
    private final ProductApprovalResponseMessagePublisher approvals;
    private final ProductProfitCalculationResponseMessagePublisher profits;

    public void publishPending() {
        for (final Transmission message : outbox.pending()) {
            switch (message.payload()) {
                case IntegrationRequest payload -> integrationRequests.publish(message.messageId(), message.flowId(), message.sagaId(), payload);
                case ApprovalResponse payload -> approvals.publish(message.messageId(), message.flowId(), message.sagaId(), payload);
                case ProfitResponse payload -> profits.publish(message.messageId(), message.flowId(), message.sagaId(), payload);
            }
            outbox.markPublished(message.messageId());
        }
    }
}
