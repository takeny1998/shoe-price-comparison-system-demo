package demo.member.application.mapper;

import demo.common.domain.valueobject.MembershipGrade;
import demo.member.application.outbox.model.delivery.DiscordDeliveryPayload;
import demo.member.application.outbox.model.opportunity.OpportunityPayload;
import demo.member.application.outbox.model.product.ProductEventPayload;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.domain.entity.Notification;
import demo.member.domain.event.NotificationCalculatedEvent;

public final class NotificationDataMapper {
    public Notification.Draft toNotification(final CreationRequest candidate) {
        return Notification.Draft.builder()
                .memberId(candidate.memberId())
                .profitId(candidate.profitId())
                .build();
    }

    public ProductEventPayload toProductPayload(final CreationRequest candidate, final MembershipGrade grade) {
        return ProductEventPayload.builder()
                .candidate(candidate)
                .grade(grade)
                .build();
    }

    public OpportunityPayload toOpportunityPayload(final CreationRequest candidate, final Notification notification) {
        return OpportunityPayload.builder()
                .profitId(candidate.profitId())
                .memberId(candidate.memberId())
                .notificationId(notification.id().value())
                .status(notification.status())
                .build();
    }

    public DiscordDeliveryPayload toDiscordDeliveryPayload(final NotificationCalculatedEvent event) {
        final Notification notification = event.notification();
        return DiscordDeliveryPayload.builder()
                .notificationId(notification.id().value())
                .memberId(notification.memberId())
                .profit(event.profit())
                .build();
    }
}
