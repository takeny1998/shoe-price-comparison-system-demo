package demo.member.application.ports.output;

import demo.common.domain.MembershipGrade;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemberCalculationOutbox {
    boolean hasStarted(NotificationCreationRequest request);

    void start(CalculationRequest request);

    Optional<CalculationRequest> findStarted(UUID sagaId);

    void markCompleted(UUID sagaId);

    List<CalculationRequest> pendingCalculations();

    void markCalculationPublished(UUID messageId);

    record CalculationRequest(UUID messageId, UUID sagaId, NotificationCreationRequest candidate, MembershipGrade grade) {}
}
