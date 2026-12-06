package demo.member.messaging;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationRequest;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberOutboundAdapter {
    private final ProductOutboxRepository calculations;
    private final OpportunityOutboxRepository receiptOutbox;
    private final Consumer<MessageEnvelope<?>> publish;
    private final Consumer<Receipt> receipts;

    public void publishPending() {
        for (final CalculationRequest request : calculations.pendingCalculations()) {
            final CreationRequest candidate = request.candidate();
            final ProfitCalculationRequest payload = new ProfitCalculationRequest(candidate.profitId(), candidate.memberId().value(),
                    candidate.buyingProductId().value(), candidate.buyingObservationId().value(),
                    candidate.sellingProductId().value(), candidate.sellingObservationId().value(),
                    candidate.buyingPrice().amount(), candidate.sellingPrice().amount(), request.grade().level());
            publish.accept(new MessageEnvelope<>(request.messageId(), candidate.flowId(), request.sagaId(), payload));
            calculations.markCalculationPublished(request.messageId());
        }
        for (final Receipt receipt : receiptOutbox.pendingReceipts()) {
            receipts.accept(receipt);
            receiptOutbox.markReceiptPublished(receipt.messageId());
        }
    }
}
