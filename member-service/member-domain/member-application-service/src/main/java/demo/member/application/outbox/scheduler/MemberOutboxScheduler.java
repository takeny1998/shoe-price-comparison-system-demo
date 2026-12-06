package demo.member.application.outbox.scheduler;

import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import demo.member.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.outbox.OutboxStatus;
import demo.outbox.OutboxScheduler;
import demo.member.application.ports.output.message.publisher.OpportunityResponseMessagePublisher;
import demo.member.application.ports.output.message.publisher.ProfitCalculationRequestMessagePublisher;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberOutboxScheduler implements OutboxScheduler {
    private final ProductOutboxHelper calculations;
    private final ProfitCalculationRequestMessagePublisher requestPublisher;
    private final OpportunityOutboxHelper receiptOutbox;
    private final OpportunityResponseMessagePublisher receiptPublisher;

    @Override
    public void processOutboxMessage() {
        for (final CalculationRequest request : calculations.findByOutboxStatus(OutboxStatus.STARTED)) {
            requestPublisher.publish(request, calculations::updateOutboxMessage);
        }
        for (final Receipt receipt : receiptOutbox.findByOutboxStatus(OutboxStatus.STARTED)) {
            receiptPublisher.publish(receipt, receiptOutbox::updateOutboxMessage);
        }
    }
}
