package demo.product.messaging.outbound;

import demo.product.application.ports.output.message.ProductOutbox;
import demo.product.application.ports.output.message.ProductOutbox.ApprovalResponse;
import demo.product.application.ports.output.message.ProductOutbox.Payload;
import demo.product.application.ports.output.message.ProductOutbox.QuoteResponse;
import demo.product.application.ports.output.message.ProductOutbox.StartIntegration;
import demo.product.messaging.mapper.ProductMessagingMapper;
import demo.product.messaging.mapper.ProductMessagingMapper.Approved;
import demo.product.messaging.mapper.ProductMessagingMapper.IntegrationStart;
import demo.product.messaging.mapper.ProductMessagingMapper.Quoted;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class ProductOutbound {
    private final ProductOutbox outbox;
    private final ProductMessagingMapper mapper;

    public ProductOutbound(ProductOutbox outbox, ProductMessagingMapper mapper) {
        this.outbox = outbox;
        this.mapper = mapper;
    }

    public boolean publishStart(Consumer<IntegrationStart> receiver) {
        return deliver(StartIntegration.class, payload -> true, payload -> receiver.accept(mapper.toMessage(payload)));
    }

    public boolean publishStart(UUID observationId, long revision, Consumer<IntegrationStart> receiver) {
        return deliver(StartIntegration.class,
                payload -> payload.observationId().equals(observationId) && payload.revision() == revision,
                payload -> receiver.accept(mapper.toMessage(payload)));
    }

    public boolean publishApproval(Consumer<Approved> receiver) {
        return deliver(ApprovalResponse.class, payload -> true, payload -> receiver.accept(mapper.toMessage(payload)));
    }

    public boolean publishQuote(Consumer<Quoted> receiver) {
        return deliver(QuoteResponse.class, payload -> true, payload -> receiver.accept(mapper.toMessage(payload)));
    }

    private <T extends Payload> boolean deliver(Class<T> type, Predicate<T> filter, Consumer<T> receiver) {
        Optional<T> pending = outbox.next(type, filter);
        if (pending.isEmpty()) {
            return false;
        }
        T payload = pending.get();
        receiver.accept(payload);
        outbox.delivered(payload);
        return true;
    }
}
