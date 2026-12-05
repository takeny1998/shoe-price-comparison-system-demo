package demo.member.application;

import demo.member.application.ports.input.NotificationMessageListener.ProfitCalculationResponse;
import demo.member.application.ports.output.DeliveryTargets;
import demo.member.application.ports.output.MemberNotificationStore;
import demo.member.application.ports.output.MemberNotificationStore.Delivery;
import demo.member.application.ports.output.MemberNotificationStore.Receipt;
import demo.member.application.ports.output.MemberRepository;
import demo.member.domain.Notification;
import demo.member.domain.NotificationDomainService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class MemberProfitCalculationSaga {
    private final MemberRepository members;
    private final MemberNotificationStore store;
    private final NotificationDomainService domain;
    private final DeliveryTargets targets;

    public MemberProfitCalculationSaga(final MemberRepository members, final MemberNotificationStore store,
                                       final NotificationDomainService domain, final DeliveryTargets targets) {
        this.members = members;
        this.store = store;
        this.domain = domain;
        this.targets = targets;
    }

    public void complete(final ProfitCalculationResponse response) {
        final var started = store.findStarted(response.sagaId())
                .filter(request -> request.candidate().memberId().equals(response.memberId())
                        && request.candidate().profitId().equals(response.profitId()));
        if (started.isEmpty()) {
            return;
        }
        final var calculation = started.get();
        final var candidate = calculation.candidate();
        final var member = members.findById(candidate.memberId()).orElse(null);
        final var notification = new Notification(null, candidate.memberId(), candidate.profitId(),
                null, null, null, null, List.of());
        final boolean hasTarget = member != null && response.failures().isEmpty() && targets.exists(member.id());
        domain.createNotification(notification, member, response.profit(), response.failures(), hasTarget);
        final var receipt = new Receipt(UUID.randomUUID(), candidate.flowId(), response.sagaId(), candidate.profitId(),
                candidate.memberId(), notification.id(), notification.status());
        final Optional<Delivery> delivery = notification.status() == Notification.Status.SATISFIED
                ? Optional.of(new Delivery(UUID.randomUUID(), notification.id(), member.id(), notification.profit()))
                : Optional.empty();
        store.complete(calculation, notification, receipt, delivery);
    }
}
