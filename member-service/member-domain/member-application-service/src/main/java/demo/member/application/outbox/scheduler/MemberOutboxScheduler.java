package demo.member.application.outbox.scheduler;

import demo.member.application.outbox.model.opportunity.Receipt;
import demo.member.application.outbox.model.product.CalculationRequest;
import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import demo.member.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.member.application.ports.output.message.publisher.OpportunityResponseMessagePublisher;
import demo.member.application.ports.output.message.publisher.ProfitCalculationRequestMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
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
