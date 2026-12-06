package demo.member.messaging.mapper;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;

public final class NotificationMessagingDataMapper {
    public NotificationMessageListener.CreationRequest toCreationRequest(final MessageEnvelope<NotificationCandidate> message) {
        final NotificationCandidate payload = message.payload();
        final ProfitNotice profit = payload.profit();
        return new NotificationMessageListener.CreationRequest(
                message.flowId(), profit.profitId(), new MemberId(payload.memberId()),
                new ProductId(profit.buyingProductId()), new ObservationId(profit.buyingObservationId()),
                new ProductId(profit.sellingProductId()), new ObservationId(profit.sellingObservationId()),
                new Money(profit.buyingPrice()), new Money(profit.sellingPrice()));
    }
}
