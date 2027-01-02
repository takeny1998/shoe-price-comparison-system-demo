package demo.notification.domain.entity;

import demo.notification.domain.valueobject.NotificationDecision;

import lombok.Builder;

@Builder
public record Member(
        String id,

        boolean subscribed,

        long discountWon,

        long minimumProfitWon,

        boolean deliveryAvailable) {
    public NotificationDecision decideNotification(final long profitWon) {
        if (!subscribed) {
            return NotificationDecision.UNSUBSCRIBED;
        }

        if (profitWon <= 0) {
            return NotificationDecision.NO_PROFIT;
        }

        if (profitWon < minimumProfitWon) {
            return NotificationDecision.BELOW_MINIMUM;
        }

        return deliveryAvailable ? NotificationDecision.ELIGIBLE : NotificationDecision.NO_DESTINATION;
    }
}
