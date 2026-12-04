package kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberOutboxMessage;

import java.util.function.BiConsumer;

public interface ProductProfitCalculationResponseMessagePublisher {

    void publish(
            @NonNull MemberOutboxMessage message,
            @NonNull BiConsumer<MemberOutboxMessage, OutboxStatus> outboxCallback);
}
