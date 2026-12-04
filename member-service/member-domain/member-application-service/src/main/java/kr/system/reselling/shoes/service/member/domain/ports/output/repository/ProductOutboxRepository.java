package kr.system.reselling.shoes.service.member.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProductOutboxMessage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductOutboxRepository {
    @NonNull ProductOutboxMessage save(@NonNull ProductOutboxMessage message);
    @NonNull Optional<ProductOutboxMessage> findBySagaIdAndType(@NonNull UUID sagaId, @NonNull String type);
    @NonNull Optional<ProductOutboxMessage> findByMemberChannelFlowAndType(
            @NonNull UUID memberId, @NonNull NotificationChannel channel, @NonNull UUID flowId, @NonNull String type);
    Optional<List<ProductOutboxMessage>> findByTypeAndOutboxStatus(@NonNull String type, @NonNull OutboxStatus status);
    void deleteByTypeAndOutboxStatusAndSagaStatusIn(
            @NonNull String type, @NonNull OutboxStatus status, @NonNull List<SagaStatus> sagaStatuses);
}
