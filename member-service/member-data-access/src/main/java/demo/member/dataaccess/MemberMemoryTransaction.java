package demo.member.dataaccess;

import demo.member.domain.valueobject.NotificationId;

import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import demo.member.domain.valueobject.NotificationStatus;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.member.application.ports.output.transaction.MemberNotificationTransaction;
import demo.member.domain.entity.Notification;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class MemberMemoryTransaction implements MemberNotificationTransaction {
    State state = new State();

    @Override
    public synchronized void execute(final Runnable operation) {
        final State previous = state;
        state = previous.copy();
        boolean committed = false;
        try {
            operation.run();
            committed = true;
        } finally {
            if (!committed) {
                state = previous;
            }
        }
    }

    record State(Map<CandidateKey, UUID> candidateSagas, Map<UUID, CalculationRequest> started,
                         Map<UUID, CalculationRequest> pendingCalculations, Map<CandidateKey, Receipt> receipts,
                         Map<UUID, Receipt> pendingReceipts, Map<NotificationKey, NotificationSnapshot> notifications,
                         Map<UUID, Delivery> pendingDeliveries, Set<UUID> completedDeliveries) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new LinkedHashMap<>(), new HashMap<>(),
                    new LinkedHashMap<>(), new HashMap<>(), new LinkedHashMap<>(), new HashSet<>());
        }

        private State copy() {
            return new State(new HashMap<>(candidateSagas), new HashMap<>(started), new LinkedHashMap<>(pendingCalculations),
                    new HashMap<>(receipts), new LinkedHashMap<>(pendingReceipts), new HashMap<>(notifications),
                    new LinkedHashMap<>(pendingDeliveries), new HashSet<>(completedDeliveries));
        }
    }

    record CandidateKey(MemberId memberId, UUID profitId, UUID flowId) {}

    record NotificationKey(MemberId memberId, UUID profitId) {}

    record NotificationSnapshot(NotificationId id, MemberId memberId, UUID profitId, NotificationStatus status,
                                        Optional<Money> minimum, Optional<Money> profit, Instant createdAt, List<String> failures) {
        NotificationSnapshot {
            failures = List.copyOf(failures);
        }

        Notification toDomain() {
            return new Notification(id, memberId, profitId, status, minimum, profit, createdAt, failures);
        }
    }
}
