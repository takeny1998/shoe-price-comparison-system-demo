package demo.member.application;

import java.util.Objects;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.input.NotificationMessageListener.ProfitCalculationResponse;
import demo.member.application.ports.output.DeliveryTargets;
import demo.member.application.ports.output.MemberNotificationStore;
import demo.member.application.ports.output.MemberNotificationStore.CalculationRequest;
import demo.member.application.ports.output.MemberNotificationStore.Delivery;
import demo.member.application.ports.output.MemberNotificationStore.Receipt;
import demo.member.application.ports.output.MemberRepository;
import demo.member.domain.Member;
import demo.member.domain.Notification;
import demo.member.domain.NotificationDomainService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberProfitCalculationSaga {
    private final MemberRepository members;
    private final MemberNotificationStore store;
    private final NotificationDomainService domain;
    private final DeliveryTargets targets;

    public void complete(final ProfitCalculationResponse response) {
        final Optional<CalculationRequest> started = store.findStarted(response.sagaId())
                .filter(request -> request.candidate().memberId().equals(response.memberId())
                        && request.candidate().profitId().equals(response.profitId()));
        if (started.isEmpty()) {
            return;
        }
        final CalculationRequest calculation = started.get();
        final NotificationCreationRequest candidate = calculation.candidate();
        final Member member = members.findById(candidate.memberId()).orElse(null);
        final Notification notification = new Notification(null, candidate.memberId(), candidate.profitId(),
                null, null, null, null, List.of());
        final boolean hasTarget = member != null && response.failures().isEmpty() && targets.exists(candidate.memberId());
        domain.createNotification(notification, member, response.profit(), response.failures(), hasTarget);
        final Receipt receipt = new Receipt(UUID.randomUUID(), candidate.flowId(), response.sagaId(), candidate.profitId(),
                candidate.memberId(), notification.id(), notification.status());
        final Optional<Delivery> delivery = notification.status() == Notification.Status.SATISFIED
                ? Optional.of(new Delivery(UUID.randomUUID(), notification.id(), candidate.memberId(),
                        Objects.requireNonNull(notification.profit())))
                : Optional.empty();
        store.complete(calculation, notification, receipt, delivery);
    }
}
