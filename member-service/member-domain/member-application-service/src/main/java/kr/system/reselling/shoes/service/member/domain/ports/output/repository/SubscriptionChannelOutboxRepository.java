package kr.system.reselling.shoes.service.member.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.outbox.model.subscriptionchannel.SubscriptionChannelOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionChannelOutboxRepository {

    @NonNull SubscriptionChannelOutboxMessage save(@NonNull SubscriptionChannelOutboxMessage outboxMessage);

    Optional<List<SubscriptionChannelOutboxMessage>> findByTypeAndOutboxStatus(
            @NonNull String type, @NonNull OutboxStatus outboxStatus);

    Optional<SubscriptionChannelOutboxMessage> findByTypeAndFlowIdAndOutboxStatus(
            @NonNull String type, @NonNull UUID flowId, @NonNull OutboxStatus outboxStatus);

    void deleteByTypeAndOutboxStatus(@NonNull String type, @NonNull OutboxStatus outboxStatus);
}
