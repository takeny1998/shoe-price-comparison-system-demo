package demo.member.messaging;

import demo.common.domain.valueobject.MemberId;
import demo.member.messaging.mapper.NotificationMessagingDataMapper;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitNoticeRouter {
    private final Consumer<MessageEnvelope<?>> publish;
    private final NotificationMessagingDataMapper mapper = new NotificationMessagingDataMapper();
    private final Set<MemberId> routes = new LinkedHashSet<>();

    public void bind(final MemberId id) {
        routes.add(id);
    }

    public void routeProfit(final MessageEnvelope<ProfitNotice> message) {
        for (final MemberId memberId : routes) {
            final UUID candidateMessageId = UUID.nameUUIDFromBytes(
                    (message.messageId() + ":" + memberId.value()).getBytes(StandardCharsets.UTF_8));
            publish.accept(new MessageEnvelope<>(candidateMessageId, message.flowId(), message.sagaId(),
                    mapper.toNotificationCandidate(memberId, message.payload())));
        }
    }
}
