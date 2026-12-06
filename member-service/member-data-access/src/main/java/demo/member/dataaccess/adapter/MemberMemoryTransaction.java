package demo.member.dataaccess.adapter;

import demo.common.domain.valueobject.MemberId;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import demo.member.application.ports.output.transaction.MemberNotificationTransaction;
import demo.member.dataaccess.mapper.NotificationDataAccessMapper.NotificationSnapshot;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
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
}
