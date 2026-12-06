package demo.member.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.common.domain.valueobject.MembershipGrade;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductOutboxRepository {
    boolean hasStarted(CreationRequest request);

    void start(CalculationRequest request);

    Optional<CalculationRequest> findStarted(UUID sagaId);

    void markCompleted(UUID sagaId);

    List<CalculationRequest> findCalculationsByOutboxStatus(OutboxStatus status);

    void updateCalculationStatus(UUID messageId, OutboxStatus status);

    record CalculationRequest(UUID messageId, UUID sagaId, CreationRequest candidate, MembershipGrade grade) {}
}
