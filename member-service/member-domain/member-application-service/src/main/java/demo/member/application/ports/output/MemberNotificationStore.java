package demo.member.application.ports.output;

import demo.common.domain.MemberId;
import demo.member.application.ports.output.MemberCalculationOutbox.CalculationRequest;
import demo.member.application.ports.output.MemberDeliveryOutbox.Delivery;
import demo.member.application.ports.output.MemberReceiptOutbox.Receipt;
import demo.member.domain.Notification;
import java.util.Optional;
import java.util.UUID;

public interface MemberNotificationStore {
    void complete(CalculationRequest calculation, Notification notification, Receipt receipt, Optional<Delivery> delivery);

    Optional<Notification> findNotification(MemberId memberId, UUID profitId);
}
