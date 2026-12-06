package demo.member.dataaccess.adapter;

import demo.outbox.memory.MemoryOutbox;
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
                         MemoryOutbox<CalculationRequest> pendingCalculations, Map<CandidateKey, Receipt> receipts,
                         MemoryOutbox<Receipt> pendingReceipts, Map<NotificationKey, NotificationSnapshot> notifications,
                         MemoryOutbox<Delivery> pendingDeliveries) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new HashMap<>(),
                    new MemoryOutbox<>(), new HashMap<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(candidateSagas), new HashMap<>(started), pendingCalculations.copy(),
                    new HashMap<>(receipts), pendingReceipts.copy(), new HashMap<>(notifications),
                    pendingDeliveries.copy());
        }
    }

    record CandidateKey(MemberId memberId, UUID profitId, UUID flowId) {}

    record NotificationKey(MemberId memberId, UUID profitId) {}
}
