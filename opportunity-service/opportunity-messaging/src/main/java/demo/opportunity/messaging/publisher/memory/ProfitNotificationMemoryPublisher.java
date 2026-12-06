package demo.opportunity.messaging.publisher.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.opportunity.application.ports.output.message.publisher.ProfitNotificationMessagePublisher;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;
import demo.opportunity.messaging.mapper.OpportunityMessagingDataMapper;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitNotificationMemoryPublisher implements ProfitNotificationMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final OpportunityMessagingDataMapper mapper = new OpportunityMessagingDataMapper();

    @Override
    public void publish(final NotificationOutboxMessage message) {
        final ProfitNotice payload = mapper.toProfitNotice(message);
        transport.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId(), payload));
    }
}
