package demo.member.application.saga;

import demo.member.domain.valueobject.NotificationStatus;

import demo.common.domain.valueobject.ProfitCalculationStatus;
import java.util.Set;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import demo.member.domain.event.NotificationCalculatedEvent;
import demo.member.domain.event.NotificationEvent;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.ProfitCalculationResponse;
import demo.member.application.ports.output.repository.DeliveryTargetRepository;
import demo.member.application.mapper.NotificationDataMapper;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.application.ports.output.transaction.MemberNotificationTransaction;
import demo.member.application.ports.output.repository.NotificationRepository;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.member.application.ports.output.repository.MemberRepository;
import demo.member.domain.entity.Member;
import demo.member.domain.entity.Notification;
import demo.member.domain.NotificationDomainService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberProfitCalculationSaga {
    private final MemberRepository members;
    private final NotificationRepository notifications;
    private final ProductOutboxRepository calculations;
    private final OpportunityOutboxRepository receipts;
    private final DeliveryOutboxRepository deliveries;
    private final MemberNotificationTransaction transaction;
    private final NotificationDomainService domain;
    private final DeliveryTargetRepository targets;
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
            final CreationRequest candidate = calculation.candidate();
            final Optional<Member> member = members.findById(candidate.memberId());
            final boolean hasTarget = member.isPresent() && response.status() == ProfitCalculationStatus.COMPLETED && targets.exists(candidate.memberId());
            final Notification.Draft draft = mapper.toNotification(candidate);
            final NotificationEvent evaluated = domain.createNotification(draft, member, Optional.ofNullable(response.profit()), response.failures(), hasTarget);
            final Notification notification = evaluated.notification();
            final Receipt receipt = mapper.toReceipt(calculation, notification);
            final Optional<Delivery> delivery = evaluated instanceof NotificationCalculatedEvent calculated
                    && notification.status() == NotificationStatus.SATISFIED
                    ? Optional.of(mapper.toDelivery(calculated))
                    : Optional.empty();
            notifications.save(notification);
            delivery.ifPresent(deliveries::saveDelivery);
            receipts.saveReceipt(receipt);
            calculations.markCompleted(calculation.sagaId());
        });
    }
}
