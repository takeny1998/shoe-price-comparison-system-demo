package demo.member.messaging.listener.memory;

import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MessageEnvelope;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;
import demo.member.messaging.mapper.NotificationMessagingDataMapper;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationCreationRequestMemoryListener {
    private final NotificationMessageListener listener;
    private final NotificationMessagingDataMapper mapper = new NotificationMessagingDataMapper();

    public void receive(final MessageEnvelope<NotificationCandidate> message) {
        listener.createNotification(mapper.toCreationRequest(message));
    }
}
