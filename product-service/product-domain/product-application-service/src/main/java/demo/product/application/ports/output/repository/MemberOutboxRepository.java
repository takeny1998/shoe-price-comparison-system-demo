package demo.product.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.member.MemberOutboxMessage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemberOutboxRepository {
    Optional<MemberOutboxMessage> findProfitResponse(UUID sagaId);

    void saveProfitResponse(MemberOutboxMessage transmission);

    void queue(MemberOutboxMessage transmission);

    List<MemberOutboxMessage> findByStatus(OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
