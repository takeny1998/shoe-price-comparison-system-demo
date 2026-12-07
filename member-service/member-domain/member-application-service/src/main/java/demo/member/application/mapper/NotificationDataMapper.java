package demo.member.application.mapper;

import demo.common.domain.valueobject.MembershipGrade;
import demo.member.application.outbox.model.delivery.DiscordDeliveryPayload;
import demo.member.application.outbox.model.opportunity.OpportunityPayload;
import demo.member.application.outbox.model.product.ProductEventPayload;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.domain.entity.Notification;
import java.util.Optional;
import java.util.List;
import demo.member.application.ports.input.handler.query.NotificationQueryHandler.NotificationResult;
import demo.member.domain.event.NotificationCalculatedEvent;

public final class NotificationDataMapper {
    public NotificationResult toNotificationResult(final Notification notification) {
        return new NotificationResult(notification.evaluatedStatus(), notification.profit(), notification.failures());
    }

    public Notification toNotification(final ProductEventPayload candidate) {
        return Notification.builder()
                .minimumAtEvaluation(Optional.empty()).profit(Optional.empty()).failures(List.of())
                .memberId(candidate.memberId())
                .profitId(candidate.profitId())
                .build();
    }

    public ProductEventPayload toProductPayload(final CreationRequest candidate, final MembershipGrade grade) {
        return ProductEventPayload.builder()
                .flowId(candidate.flowId())
                .profitId(candidate.profitId())
                .memberId(candidate.memberId())
                .buyingProductId(candidate.buyingProductId())
                .buyingObservationId(candidate.buyingObservationId())
                .sellingProductId(candidate.sellingProductId())
                .sellingObservationId(candidate.sellingObservationId())
                .buyingPrice(candidate.buyingPrice())
                .sellingPrice(candidate.sellingPrice())
                .grade(grade)
                .build();
    }

    public OpportunityPayload toOpportunityPayload(final ProductEventPayload candidate, final Notification notification) {
        return OpportunityPayload.builder()
                .profitId(candidate.profitId())
                .memberId(candidate.memberId())
                .notificationId(notification.notificationId().value())
                .status(notification.evaluatedStatus())
                .build();
    }

    public DiscordDeliveryPayload toDiscordDeliveryPayload(final NotificationCalculatedEvent event) {
        final Notification notification = event.notification();
        return DiscordDeliveryPayload.builder()
                .notificationId(notification.notificationId().value())
                .memberId(notification.memberId())
                .profit(event.profit())
                .build();
    }
}
