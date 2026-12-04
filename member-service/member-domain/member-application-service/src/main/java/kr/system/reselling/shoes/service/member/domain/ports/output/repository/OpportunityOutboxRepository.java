package kr.system.reselling.shoes.service.member.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpportunityOutboxRepository {

    @NonNull OpportunityOutboxMessage save(@NonNull OpportunityOutboxMessage outboxMessage);

    Optional<List<OpportunityOutboxMessage>> findByTypeAndOutboxStatus(
            @NonNull String type, @NonNull OutboxStatus outboxStatus);

    @NonNull Optional<OpportunityOutboxMessage> findByTypeAndMemberIdAndChannelAndFlowId(
            @NonNull String type, @NonNull UUID memberId, @NonNull NotificationChannel channel, @NonNull UUID flowId);

    Optional<OpportunityOutboxMessage> findByTypeAndMemberIdAndChannelAndFlowIdAndOutboxStatus(
            @NonNull String type,
            @NonNull UUID memberId,
            @NonNull NotificationChannel channel,
            @NonNull UUID flowId,
            @NonNull OutboxStatus outboxStatus);
}
