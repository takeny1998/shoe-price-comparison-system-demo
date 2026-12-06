package demo.member.application.saga;

import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.member.application.MemberSagaHelper;
import demo.member.application.mapper.NotificationDataMapper;
import demo.member.application.outbox.model.delivery.DiscordDeliveryPayload;
import demo.member.application.outbox.model.opportunity.OpportunityPayload;
import demo.member.application.outbox.model.product.CalculationRequest;
import demo.member.application.outbox.scheduler.delivery.DeliveryOutboxHelper;
import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import demo.member.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.ProfitCalculationResponse;
import demo.member.application.ports.output.repository.DeliveryTargetRepository;
import demo.member.application.ports.output.repository.MemberRepository;
import demo.member.application.ports.output.repository.NotificationRepository;
import demo.member.application.ports.output.transaction.MemberNotificationTransaction;
import demo.member.domain.NotificationDomainService;
import demo.member.domain.entity.Member;
import demo.member.domain.entity.Notification;
import demo.member.domain.event.NotificationCalculatedEvent;
import demo.member.domain.event.NotificationEvent;
import demo.member.domain.valueobject.NotificationStatus;
import demo.saga.SagaStep;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberProfitCalculationSaga implements SagaStep<ProfitCalculationResponse> {
    private final MemberRepository members;
    private final NotificationRepository notifications;
    private final ProductOutboxHelper calculations;
    private final OpportunityOutboxHelper receipts;
    private final DeliveryOutboxHelper deliveries;
    private final MemberNotificationTransaction transaction;
    private final NotificationDomainService domain;
    private final DeliveryTargetRepository targets;
    private final Validator validator;
    private final NotificationDataMapper mapper = new NotificationDataMapper();

    private final MemberSagaHelper sagaHelper = new MemberSagaHelper();

    @Override
    public void process(final ProfitCalculationResponse response) {
        complete(response);
    }

    @Override
    public void rollback(final ProfitCalculationResponse response) {
        complete(response);
    }

    private void complete(final ProfitCalculationResponse response) {
        final Set<ConstraintViolation<ProfitCalculationResponse>> violations = validator.validate(response);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        transaction.execute(() -> {
            final Optional<CalculationRequest> started = calculations.findStarted(response.sagaId())
                    .filter(request -> request.payload().candidate().memberId().equals(response.memberId())
                            && request.payload().candidate().profitId().equals(response.profitId()));
            if (started.isEmpty()) {
                return;
            }
            final CalculationRequest calculation = started.get();
            final CreationRequest candidate = calculation.payload().candidate();
            final Optional<Member> member = members.findById(candidate.memberId());
            final boolean hasTarget = member.isPresent() && response.status() == ProfitCalculationStatus.COMPLETED && targets.exists(candidate.memberId());
            final Notification.Draft draft = mapper.toNotification(candidate);
            final NotificationEvent evaluated = domain.createNotification(draft, member, Optional.ofNullable(response.profit()), response.failures(), hasTarget);
            final Notification notification = evaluated.notification();
            final OpportunityPayload receipt = mapper.toOpportunityPayload(candidate, notification);
            final Optional<DiscordDeliveryPayload> delivery = evaluated instanceof NotificationCalculatedEvent calculated
                    && notification.status() == NotificationStatus.SATISFIED
                    ? Optional.of(mapper.toDiscordDeliveryPayload(calculated))
                    : Optional.empty();
            notifications.save(notification);
            delivery.ifPresent(deliveries::saveDiscordDelivery);
            receipts.saveOpportunityOutboxMessage(candidate.flowId(), calculation.sagaId(), receipt);
            calculations.updateSagaStatus(calculation, sagaHelper.notificationStatusToSagaStatus(notification.status()));
        });
    }
}
