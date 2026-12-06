package demo.member.dataaccess;

import demo.member.domain.valueobject.NotificationStatus;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.application.ports.output.transaction.MemberNotificationTransaction;
import demo.member.application.ports.output.repository.NotificationRepository;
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

public final class MemoryNotificationRepository
        implements NotificationRepository, ProductOutboxRepository, OpportunityOutboxRepository,
                   DeliveryOutboxRepository, MemberNotificationTransaction {
    private State state = new State();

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

    @Override
    public synchronized boolean hasStarted(final CreationRequest request) {
        return state.candidateSagas().containsKey(new CandidateKey(request.memberId(), request.profitId(), request.flowId()));
    }

    @Override
    public synchronized Optional<Receipt> findReceipt(final CreationRequest request) {
        return Optional.ofNullable(state.receipts().get(new CandidateKey(request.memberId(), request.profitId(), request.flowId())));
    }

    @Override
    public synchronized void saveReceipt(final Receipt receipt) {
        state.receipts().put(new CandidateKey(receipt.memberId(), receipt.profitId(), receipt.flowId()), receipt);
        state.pendingReceipts().put(receipt.messageId(), receipt);
    }

    @Override
    public synchronized void queueReceipt(final Receipt receipt) {
        state.pendingReceipts().putIfAbsent(receipt.messageId(), receipt);
    }

    @Override
    public synchronized void start(final CalculationRequest request) {
        final CreationRequest candidate = request.candidate();
        state.candidateSagas().put(new CandidateKey(candidate.memberId(), candidate.profitId(), candidate.flowId()), request.sagaId());
        state.started().put(request.sagaId(), request);
        state.pendingCalculations().put(request.messageId(), request);
    }

    @Override
    public synchronized Optional<CalculationRequest> findStarted(final UUID sagaId) {
        return Optional.ofNullable(state.started().get(sagaId));
    }

    @Override
    public synchronized void markCompleted(final UUID sagaId) {
        state.started().remove(sagaId);
    }

    @Override
    public synchronized void save(final Notification notification) {
        final NotificationSnapshot snapshot = new NotificationSnapshot(notification.id(), notification.memberId(), notification.profitId(),
                notification.status(), notification.minimumAtEvaluation(), notification.profit(),
                notification.createdAt(), notification.failures());
        state.notifications().put(new NotificationKey(notification.memberId(), notification.profitId()), snapshot);
    }

    @Override
    public synchronized Optional<Notification> findNotification(final MemberId memberId, final UUID profitId) {
        return Optional.ofNullable(state.notifications().get(new NotificationKey(memberId, profitId)))
                .map(NotificationSnapshot::toDomain);
    }

    @Override
    public synchronized List<CalculationRequest> pendingCalculations() {
        return List.copyOf(state.pendingCalculations().values());
    }

    @Override
    public synchronized void markCalculationPublished(final UUID messageId) {
        state.pendingCalculations().remove(messageId);
    }

    @Override
    public synchronized List<Receipt> pendingReceipts() {
        return List.copyOf(state.pendingReceipts().values());
    }

    @Override
    public synchronized void markReceiptPublished(final UUID messageId) {
        state.pendingReceipts().remove(messageId);
    }

    @Override
    public synchronized void saveDelivery(final Delivery delivery) {
        state.pendingDeliveries().put(delivery.messageId(), delivery);
    }

    @Override
    public synchronized List<Delivery> pendingDeliveries() {
        return List.copyOf(state.pendingDeliveries().values());
    }

    @Override
    public synchronized void markDeliveryCompleted(final UUID messageId) {
        if (state.pendingDeliveries().remove(messageId) != null) {
            state.completedDeliveries().add(messageId);
        }
    }

    @Override
    public synchronized boolean deliveryCompleted(final UUID messageId) {
        return state.completedDeliveries().contains(messageId);
    }

    private record State(Map<CandidateKey, UUID> candidateSagas, Map<UUID, CalculationRequest> started,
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

    private record CandidateKey(MemberId memberId, UUID profitId, UUID flowId) {}

    private record NotificationKey(MemberId memberId, UUID profitId) {}

    private record NotificationSnapshot(UUID id, MemberId memberId, UUID profitId, NotificationStatus status,
                                        Optional<Money> minimum, Optional<Money> profit, Instant createdAt, List<String> failures) {
        NotificationSnapshot {
            failures = List.copyOf(failures);
        }

        Notification toDomain() {
            return new Notification(id, memberId, profitId, status, minimum, profit, createdAt, failures);
        }
    }
}
