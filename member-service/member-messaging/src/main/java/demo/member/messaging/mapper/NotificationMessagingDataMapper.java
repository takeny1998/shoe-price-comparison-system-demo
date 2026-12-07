package demo.member.messaging.mapper;

import demo.common.domain.valueobject.MemberId;
import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.messaging.message.DiscordDeliveryMessage;
import demo.member.messaging.message.OpportunityReceiptMessage;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;

public final class NotificationMessagingDataMapper {
    public DiscordDeliveryMessage toDeliveryMessage(final DeliveryOutboxMessage delivery) {
        return DiscordDeliveryMessage.builder()
                .messageId(delivery.messageId())
                .memberId(delivery.payload().memberId().value())
                .notificationId(delivery.payload().notificationId())
                .profit(delivery.payload().profit().amount())
                .build();
    }

    public OpportunityReceiptMessage toReceiptMessage(final OpportunityOutboxMessage receipt) {
        return OpportunityReceiptMessage.builder()
                .messageId(receipt.messageId())
                .flowId(receipt.flowId())
                .sagaId(receipt.sagaId())
                .memberId(receipt.payload().memberId().value())
                .profitId(receipt.payload().profitId())
                .notificationId(receipt.payload().notificationId())
                .status(receipt.payload().status().name())
                .build();
    }

    public NotificationCandidate toNotificationCandidate(final MemberId memberId, final ProfitNotice notice) {
        return new NotificationCandidate(memberId.value(), notice);
    }

    public NotificationMessageListener.CreationRequest toCreationRequest(final MessageEnvelope<NotificationCandidate> message) {
        final NotificationCandidate payload = message.payload();
        final ProfitNotice profit = payload.profit();
        return NotificationMessageListener.CreationRequest.builder()
                .flowId(message.flowId())
                .profitId(profit.profitId())
                .memberId(new MemberId(payload.memberId()))
                .buyingProductId(new ProductId(profit.buyingProductId()))
                .buyingObservationId(new ObservationId(profit.buyingObservationId()))
                .sellingProductId(new ProductId(profit.sellingProductId()))
                .sellingObservationId(new ObservationId(profit.sellingObservationId()))
                .buyingPrice(new Money(profit.buyingPrice()))
                .sellingPrice(new Money(profit.sellingPrice()))
                .build();
    }
}
