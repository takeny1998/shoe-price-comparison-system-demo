package demo.catalog.messaging.outbound;

import demo.catalog.application.ports.output.message.CatalogOutbox;
import demo.catalog.application.ports.output.message.CatalogOutbox.Destination;
import demo.catalog.messaging.mapper.CatalogMessagingMapper;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Changed;

import java.util.function.Consumer;

public final class CatalogOutbound {
    private final CatalogOutbox outbox;
    private final CatalogMessagingMapper mapper;

    public CatalogOutbound(CatalogOutbox outbox, CatalogMessagingMapper mapper) {
        this.outbox = outbox;
        this.mapper = mapper;
    }

    public boolean publishNext(Destination destination, Consumer<Changed> receiver) {
        var pending = outbox.next(destination);
        if (pending.isEmpty()) {
            return false;
        }
        var payload = pending.get();
        receiver.accept(mapper.toMessage(payload));
        outbox.delivered(payload.eventId(), destination);
        return true;
    }
}
