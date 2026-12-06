package demo.member.application.outbox.scheduler;

import demo.member.application.ports.output.message.publisher.OpportunityResponseMessagePublisher;
import demo.member.application.ports.output.message.publisher.ProfitCalculationRequestMessagePublisher;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberOutboxScheduler {
    private final ProductOutboxRepository calculations;
    private final ProfitCalculationRequestMessagePublisher requestPublisher;
    private final OpportunityOutboxRepository receiptOutbox;
    private final OpportunityResponseMessagePublisher receiptPublisher;

    public void publishPending() {
        for (final CalculationRequest request : calculations.pendingCalculations()) {
            requestPublisher.publish(request);
            calculations.markCalculationPublished(request.messageId());
        }
        for (final Receipt receipt : receiptOutbox.pendingReceipts()) {
            receiptPublisher.publish(receipt);
            receiptOutbox.markReceiptPublished(receipt.messageId());
        }
    }
}
