package demo.member.application;

import demo.common.domain.ProfitCalculationStatus;
import java.util.Set;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import demo.member.domain.event.NotificationCalculatedEvent;
import demo.member.domain.event.NotificationEvent;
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
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberProfitCalculationSaga {
    private final MemberRepository members;
    private final MemberNotificationStore store;
    private final NotificationDomainService domain;
    private final DeliveryTargets targets;
    private final Validator validator;

    public void complete(final ProfitCalculationResponse response) {
        final Set<ConstraintViolation<ProfitCalculationResponse>> violations = validator.validate(response);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        final Optional<CalculationRequest> started = store.findStarted(response.sagaId())
                .filter(request -> request.candidate().memberId().equals(response.memberId())
                        && request.candidate().profitId().equals(response.profitId()));
        if (started.isEmpty()) {
            return;
        }
        final CalculationRequest calculation = started.get();
        final NotificationCreationRequest candidate = calculation.candidate();
        final Optional<Member> member = members.findById(candidate.memberId());
        final boolean hasTarget = member.isPresent() && response.status() == ProfitCalculationStatus.COMPLETED && targets.exists(candidate.memberId());
        final Notification.Draft draft = new Notification.Draft(candidate.memberId(), candidate.profitId());
        final NotificationEvent evaluated = domain.createNotification(draft, member, Optional.ofNullable(response.profit()), response.failures(), hasTarget);
        final Notification notification = evaluated.notification();
        final Receipt receipt = new Receipt(UUID.randomUUID(), candidate.flowId(), response.sagaId(), candidate.profitId(),
                candidate.memberId(), notification.id(), notification.status());
        final Optional<Delivery> delivery = evaluated instanceof NotificationCalculatedEvent calculated
                && notification.status() == Notification.Status.SATISFIED
                ? Optional.of(new Delivery(UUID.randomUUID(), notification.id(), candidate.memberId(), calculated.profit()))
                : Optional.empty();
        store.complete(calculation, notification, receipt, delivery);
    }
}
