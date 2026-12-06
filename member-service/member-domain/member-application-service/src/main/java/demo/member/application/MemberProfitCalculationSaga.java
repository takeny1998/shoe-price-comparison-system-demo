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
import demo.member.application.mapper.NotificationDataMapper;
import demo.member.application.ports.output.MemberCalculationOutbox;
import demo.member.application.ports.output.MemberDeliveryOutbox;
import demo.member.application.ports.output.MemberReceiptOutbox;
import demo.member.application.ports.output.NotificationEvaluationTransaction;
import demo.member.application.ports.output.NotificationRepository;
import demo.member.application.ports.output.MemberCalculationOutbox.CalculationRequest;
import demo.member.application.ports.output.MemberDeliveryOutbox.Delivery;
import demo.member.application.ports.output.MemberReceiptOutbox.Receipt;
import demo.member.application.ports.output.MemberRepository;
import demo.member.domain.Member;
import demo.member.domain.Notification;
import demo.member.domain.NotificationDomainService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberProfitCalculationSaga {
    private final MemberRepository members;
    private final NotificationRepository notifications;
    private final MemberCalculationOutbox calculations;
    private final MemberReceiptOutbox receipts;
    private final MemberDeliveryOutbox deliveries;
    private final NotificationEvaluationTransaction transaction;
    private final NotificationDomainService domain;
    private final DeliveryTargets targets;
    private final Validator validator;
    private final NotificationDataMapper mapper = new NotificationDataMapper();

    public void complete(final ProfitCalculationResponse response) {
        final Set<ConstraintViolation<ProfitCalculationResponse>> violations = validator.validate(response);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        transaction.execute(() -> {
            final Optional<CalculationRequest> started = calculations.findStarted(response.sagaId())
                    .filter(request -> request.candidate().memberId().equals(response.memberId())
                            && request.candidate().profitId().equals(response.profitId()));
            if (started.isEmpty()) {
                return;
            }
            final CalculationRequest calculation = started.get();
            final NotificationCreationRequest candidate = calculation.candidate();
            final Optional<Member> member = members.findById(candidate.memberId());
            final boolean hasTarget = member.isPresent() && response.status() == ProfitCalculationStatus.COMPLETED && targets.exists(candidate.memberId());
            final Notification.Draft draft = mapper.toNotification(candidate);
            final NotificationEvent evaluated = domain.createNotification(draft, member, Optional.ofNullable(response.profit()), response.failures(), hasTarget);
            final Notification notification = evaluated.notification();
            final Receipt receipt = mapper.toReceipt(calculation, notification);
            final Optional<Delivery> delivery = evaluated instanceof NotificationCalculatedEvent calculated
                    && notification.status() == Notification.Status.SATISFIED
                    ? Optional.of(mapper.toDelivery(calculated))
                    : Optional.empty();
            notifications.save(notification);
            delivery.ifPresent(deliveries::saveDelivery);
            receipts.saveReceipt(receipt);
            calculations.markCompleted(calculation.sagaId());
        });
    }
}
