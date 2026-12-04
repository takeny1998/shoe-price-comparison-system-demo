package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberOutboxMessage;

import java.util.List;
import java.util.Optional;

public interface MemberOutboxRepository {

    @NonNull MemberOutboxMessage save(@NonNull MemberOutboxMessage message);

    @NonNull Optional<MemberOutboxMessage> findByTypeAndSagaId(@NonNull String type, java.util.@NonNull UUID sagaId);

    Optional<List<MemberOutboxMessage>> findByTypeAndOutboxStatus(
            @NonNull String type,
            @NonNull OutboxStatus outboxStatus);

    void deleteByTypeAndOutboxStatus(@NonNull String type, @NonNull OutboxStatus outboxStatus);
}
