package demo.product.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.member.MemberOutboxMessage;
import java.util.function.BiConsumer;

public interface ProductProfitCalculationResponseMessagePublisher {
    void publish(MemberOutboxMessage message, BiConsumer<MemberOutboxMessage, OutboxStatus> callback);
}
