package kr.system.reselling.shoes.service.member.domain;

import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import kr.system.reselling.shoes.service.member.domain.event.NotificationCalculatedEvent;
import kr.system.reselling.shoes.service.member.domain.event.NotificationEvent;
import kr.system.reselling.shoes.service.member.domain.event.NotificationFailedEvent;
import kr.system.reselling.shoes.service.member.domain.exception.NotificationDomainException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public class NotificationDomainServiceImpl implements NotificationDomainService {
    private final Clock clock;

    @Override
    public @NonNull NotificationEvent createNotification(
            final @NonNull Notification notification,
            final @Nullable Member member,
            final @NonNull ProfitCalculationStatus calculationStatus,
            final @Nullable Money profit,
            final @NonNull List<String> calculationFailureMessages,
            final boolean deliveryTargetAvailable) {
        final Instant occurredAt = clock.instant();

        notification.validate();

        if (notification.getChannel()
                != NotificationChannel.DISCORD) {
            throw new NotificationDomainException(
                    "지원하지 않는 Notification channel입니다. channel="
                            + notification.getChannel());
        }

        if (calculationStatus != ProfitCalculationStatus.FAILED
                && calculationStatus != ProfitCalculationStatus.COMPLETED) {
            throw new NotificationDomainException(
                    "완료되지 않은 ProfitCalculation입니다. status=" + calculationStatus);
        }
        if (calculationStatus == ProfitCalculationStatus.FAILED) {
            notification.initializeFailed(occurredAt, calculationFailureMessages);
            return failed(notification, occurredAt);
        }
        notification.initialize(occurredAt);

        if (member == null) {
            notification.fail(List.of("Notification 대상 Member가 존재하지 않습니다."));
            return failed(notification, occurredAt);
        }

        if (!member.isSubscribedTo(notification.getChannel())) {
            notification.fail(List.of("Notification channel 구독이 비활성화되어 있습니다."));
            return failed(notification, occurredAt);
        }

        if (!Money.isPositive(profit)) {
            notification.fail(List.of("Notification 수익성 조건을 충족하지 못했습니다."));
            return failed(notification, occurredAt);
        }

        final Money minimum = member.getNotificationSettings().minimumProfit();
        notification.recordMinimumProfitAtEvaluation(minimum);

        if (profit.getAmount().compareTo(minimum.getAmount()) < 0) {
            notification.calculate();
            return calculated(notification, profit, occurredAt);
        }

        if (!deliveryTargetAvailable) {
            notification.fail(List.of("Discord 알림 연동 대상이 존재하지 않습니다."));
            return failed(notification, occurredAt);
        }

        notification.calculate();
        notification.satisfy();
        return calculated(notification, profit, occurredAt);
    }

    private @NonNull NotificationCalculatedEvent calculated(
            final @NonNull Notification notification,
            final @NonNull Money profit,
            final @NonNull Instant occurredAt) {
        return NotificationCalculatedEvent.builder()
                .notification(notification)
                .profit(profit)
                .createdAt(occurredAt)
                .build();
    }

    private @NonNull NotificationFailedEvent failed(
            final @NonNull Notification notification,
            final @NonNull Instant occurredAt) {
        return NotificationFailedEvent.builder()
                .notification(notification)
                .createdAt(occurredAt)
                .build();
    }

}
