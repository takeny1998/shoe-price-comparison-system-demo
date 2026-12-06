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
        return new Notification.Draft(candidate.memberId(), candidate.profitId());
    }

    public ProductEventPayload toProductPayload(final CreationRequest candidate, final MembershipGrade grade) {
        return new ProductEventPayload(candidate, grade);
    }

    public OpportunityPayload toOpportunityPayload(final CreationRequest candidate, final Notification notification) {
        return new OpportunityPayload(candidate.profitId(), candidate.memberId(), notification.id().value(), notification.status());
    }

    public DiscordDeliveryPayload toDiscordDeliveryPayload(final NotificationCalculatedEvent event) {
        final Notification notification = event.notification();
        return new DiscordDeliveryPayload(notification.id().value(), notification.memberId(), event.profit());
    }
}
