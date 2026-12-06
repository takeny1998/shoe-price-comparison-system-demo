package demo.member.messaging;

import lombok.RequiredArgsConstructor;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@RequiredArgsConstructor
public final class MemberNotificationMessageAdapter {
    private final NotificationMessageListener listener;
    private final Consumer<MessageEnvelope<?>> publish;
    private final Set<MemberId> routes = new LinkedHashSet<>();

    public void bind(final MemberId id) {
        routes.add(id);
    }

    public void routeProfit(final MessageEnvelope<ProfitNotice> message) {
        for (final MemberId memberId : routes) {
            final UUID candidateMessageId = UUID.nameUUIDFromBytes(
                    (message.messageId() + ":" + memberId.value()).getBytes(StandardCharsets.UTF_8));
            publish.accept(new MessageEnvelope<>(candidateMessageId, message.flowId(), message.sagaId(),
                    new NotificationCandidate(memberId.value(), message.payload())));
        }
    }

    public void receiveCandidate(final MessageEnvelope<NotificationCandidate> message) {
        final NotificationCandidate payload = message.payload();
        final ProfitNotice profit = payload.profit();
        listener.createNotification(new NotificationMessageListener.CreationRequest(
                message.flowId(), profit.profitId(), new MemberId(payload.memberId()),
                new ProductId(profit.buyingProductId()), new ObservationId(profit.buyingObservationId()),
                new ProductId(profit.sellingProductId()), new ObservationId(profit.sellingObservationId()),
                new Money(profit.buyingPrice()), new Money(profit.sellingPrice())));
    }
}
