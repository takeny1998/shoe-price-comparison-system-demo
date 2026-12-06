package demo.member.application.mapper;

import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.member.domain.entity.Notification;
import demo.member.domain.event.NotificationCalculatedEvent;
import java.util.UUID;

public final class NotificationDataMapper {
    public Notification.Draft toNotification(final CreationRequest candidate) {
        return new Notification.Draft(candidate.memberId(), candidate.profitId());
    }

    public Receipt toReceipt(final CalculationRequest calculation, final Notification notification) {
        final CreationRequest candidate = calculation.candidate();
        return new Receipt(UUID.randomUUID(), candidate.flowId(), calculation.sagaId(), candidate.profitId(),
                candidate.memberId(), notification.id().value(), notification.status());
    }

    public Delivery toDelivery(final NotificationCalculatedEvent event) {
        final Notification notification = event.notification();
        return new Delivery(UUID.randomUUID(), notification.id().value(), notification.memberId(), event.profit());
    }
}
