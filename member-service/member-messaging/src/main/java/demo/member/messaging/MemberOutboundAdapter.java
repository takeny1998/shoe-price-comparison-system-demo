package demo.member.messaging;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationRequest;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.output.MemberNotificationStore;
import demo.member.application.ports.output.MemberNotificationStore.CalculationRequest;
import demo.member.application.ports.output.MemberNotificationStore.Receipt;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberOutboundAdapter {
    private final MemberNotificationStore store;
    private final Consumer<MessageEnvelope<?>> publish;
    private final Consumer<Receipt> receipts;

    public void publishPending() {
        for (final CalculationRequest request : store.pendingCalculations()) {
            final NotificationCreationRequest candidate = request.candidate();
            final ProfitCalculationRequest payload = new ProfitCalculationRequest(candidate.profitId(), candidate.memberId().value(),
                    candidate.buyingProductId().value(), candidate.buyingObservationId().value(),
                    candidate.sellingProductId().value(), candidate.sellingObservationId().value(),
                    candidate.buyingPrice().amount(), candidate.sellingPrice().amount(), request.grade().level());
            publish.accept(new MessageEnvelope<>(request.messageId(), candidate.flowId(), request.sagaId(), payload));
            store.markCalculationPublished(request.messageId());
        }
        for (final Receipt receipt : store.pendingReceipts()) {
            receipts.accept(receipt);
            store.markReceiptPublished(receipt.messageId());
        }
    }
}
