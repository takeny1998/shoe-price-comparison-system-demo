package demo.integration.messaging.outbound;

import demo.integration.application.ports.output.message.IntegrationOutbox;
import demo.integration.messaging.mapper.IntegrationMessagingMapper;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.Message;

import java.util.function.Predicate;

public final class IntegrationOutbound {
    private final IntegrationOutbox outbox;
    private final IntegrationMessagingMapper mapper;

    public IntegrationOutbound(IntegrationOutbox outbox, IntegrationMessagingMapper mapper) {
        this.outbox = outbox;
        this.mapper = mapper;
    }

    public boolean hasPending() {
        return outbox.next().isPresent();
    }

    public boolean publishNext(Predicate<Message> receiver) {
        var pending = outbox.next();
        if (pending.isEmpty()) {
            return false;
        }
        var payload = pending.get();
        if (receiver.test(mapper.toMessage(payload))) {
            outbox.delivered(payload);
        }
        return true;
    }
}
