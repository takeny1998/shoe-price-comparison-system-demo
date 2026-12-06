package demo.member.application.mapper;

import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.output.MemberCalculationOutbox.CalculationRequest;
import demo.member.application.ports.output.MemberDeliveryOutbox.Delivery;
import demo.member.application.ports.output.MemberReceiptOutbox.Receipt;
import demo.member.domain.Notification;
import demo.member.domain.event.NotificationCalculatedEvent;
import java.util.UUID;

public final class NotificationDataMapper {
    public Notification.Draft toNotification(final NotificationCreationRequest candidate) {
        return new Notification.Draft(candidate.memberId(), candidate.profitId());
    }

    public Receipt toReceipt(final CalculationRequest calculation, final Notification notification) {
        final NotificationCreationRequest candidate = calculation.candidate();
        return new Receipt(UUID.randomUUID(), candidate.flowId(), calculation.sagaId(), candidate.profitId(),
                candidate.memberId(), notification.id(), notification.status());
    }

    public Delivery toDelivery(final NotificationCalculatedEvent event) {
        final Notification notification = event.notification();
        return new Delivery(UUID.randomUUID(), notification.id(), notification.memberId(), event.profit());
    }
}
