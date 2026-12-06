package demo.member.dataaccess;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.output.MemberCalculationOutbox;
import demo.member.application.ports.output.MemberDeliveryOutbox;
import demo.member.application.ports.output.MemberNotificationStore;
import demo.member.application.ports.output.MemberReceiptOutbox;
import demo.member.domain.Notification;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class MemoryNotificationRepository implements MemberNotificationStore, MemberCalculationOutbox, MemberReceiptOutbox, MemberDeliveryOutbox {
    private final Map<CandidateKey, UUID> candidateSagas = new HashMap<>();
    private final Map<UUID, CalculationRequest> started = new HashMap<>();
    private final Map<UUID, CalculationRequest> pendingCalculations = new LinkedHashMap<>();
    private final Map<CandidateKey, Receipt> receipts = new HashMap<>();
    private final Map<UUID, Receipt> pendingReceipts = new LinkedHashMap<>();
    private final Map<NotificationKey, NotificationSnapshot> notifications = new HashMap<>();
    private final Map<UUID, Delivery> pendingDeliveries = new LinkedHashMap<>();
    private final Set<UUID> completedDeliveries = new HashSet<>();

    @Override
    public boolean hasStarted(final NotificationCreationRequest request) {
        return candidateSagas.containsKey(new CandidateKey(request.memberId(), request.profitId(), request.flowId()));
    }

    @Override
    public Optional<Receipt> findReceipt(final NotificationCreationRequest request) {
        return Optional.ofNullable(receipts.get(new CandidateKey(request.memberId(), request.profitId(), request.flowId())));
    }

    @Override
    public void queueReceipt(final Receipt receipt) {
        pendingReceipts.putIfAbsent(receipt.messageId(), receipt);
    }

    @Override
    public void start(final CalculationRequest request) {
        final NotificationCreationRequest candidate = request.candidate();
        candidateSagas.put(new CandidateKey(candidate.memberId(), candidate.profitId(), candidate.flowId()), request.sagaId());
        started.put(request.sagaId(), request);
        pendingCalculations.put(request.messageId(), request);
    }

    @Override
    public Optional<CalculationRequest> findStarted(final UUID sagaId) {
        return Optional.ofNullable(started.get(sagaId));
    }

    @Override
    public void complete(final CalculationRequest calculation, final Notification notification,
                         final Receipt receipt, final Optional<Delivery> delivery) {
        final NotificationCreationRequest candidate = calculation.candidate();
        final CandidateKey key = new CandidateKey(candidate.memberId(), candidate.profitId(), candidate.flowId());
        final NotificationSnapshot snapshot = new NotificationSnapshot(notification.id(), notification.memberId(), notification.profitId(),
                notification.status(), notification.minimumAtEvaluation(), notification.profit(),
                notification.createdAt(), notification.failures());
        notifications.put(new NotificationKey(candidate.memberId(), candidate.profitId()), snapshot);
        receipts.put(key, receipt);
        pendingReceipts.put(receipt.messageId(), receipt);
        delivery.ifPresent(message -> pendingDeliveries.put(message.messageId(), message));
        started.remove(calculation.sagaId());
    }

    @Override
    public Optional<Notification> findNotification(final MemberId memberId, final UUID profitId) {
        return Optional.ofNullable(notifications.get(new NotificationKey(memberId, profitId)))
                .map(NotificationSnapshot::toDomain);
    }

    @Override
    public List<CalculationRequest> pendingCalculations() { return List.copyOf(pendingCalculations.values()); }

    @Override
    public void markCalculationPublished(final UUID messageId) { pendingCalculations.remove(messageId); }

    @Override
    public List<Receipt> pendingReceipts() { return List.copyOf(pendingReceipts.values()); }

    @Override
    public void markReceiptPublished(final UUID messageId) { pendingReceipts.remove(messageId); }

    @Override
    public List<Delivery> pendingDeliveries() { return List.copyOf(pendingDeliveries.values()); }

    @Override
    public void markDeliveryCompleted(final UUID messageId) {
        if (pendingDeliveries.remove(messageId) != null) {
            completedDeliveries.add(messageId);
        }
    }

    @Override
    public boolean deliveryCompleted(final UUID messageId) {
        return completedDeliveries.contains(messageId);
    }

    private record CandidateKey(MemberId memberId, UUID profitId, UUID flowId) {}
    private record NotificationKey(MemberId memberId, UUID profitId) {}
    private record NotificationSnapshot(UUID id, MemberId memberId, UUID profitId, Notification.Status status,
                                        Optional<Money> minimum, Optional<Money> profit, Instant createdAt, List<String> failures) {
        NotificationSnapshot {
            failures = List.copyOf(failures);
        }

        Notification toDomain() {
            return new Notification(id, memberId, profitId, status, minimum, profit, createdAt, failures);
        }
    }
}
