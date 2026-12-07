package demo.member.domain;

import demo.member.domain.entity.Member;
import demo.member.domain.entity.Notification;

import demo.member.domain.event.NotificationCalculatedEvent;
import demo.member.domain.event.NotificationEvent;
import demo.member.domain.event.NotificationFailedEvent;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

import demo.common.domain.valueobject.Money;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public final class NotificationDomainServiceImpl implements NotificationDomainService {
    private final Clock clock;

    @Override
    public NotificationEvent createNotification(final Notification.Draft draft,
                                                         final Optional<Member> member, final Optional<Money> calculatedProfit,
                                                         final List<String> calculationFailures, final boolean deliveryTargetAvailable) {
        final Instant createdAt = clock.instant();
        final Notification notification = draft.initialize(createdAt);
        if (!calculationFailures.isEmpty()) {
            notification.fail(calculationFailures);
            return NotificationFailedEvent.builder()
                    .notification(notification)
                    .createdAt(createdAt)
                    .build();
        }
        if (member.isEmpty()) {
            notification.fail(List.of("알림 대상 회원이 없습니다."));
            return NotificationFailedEvent.builder()
                    .notification(notification)
                    .createdAt(createdAt)
                    .build();
        }
        if (!member.get().settings().subscribed()) {
            notification.fail(List.of("알림 구독이 비활성 상태입니다."));
            return NotificationFailedEvent.builder()
                    .notification(notification)
                    .createdAt(createdAt)
                    .build();
        }
        if (calculatedProfit.isEmpty() || !calculatedProfit.get().isPositive()) {
            notification.fail(List.of("양수 수익 후보가 없습니다."));
            return NotificationFailedEvent.builder()
                    .notification(notification)
                    .createdAt(createdAt)
                    .build();
        }
        final Money profit = calculatedProfit.get();
        final Money minimum = member.get().settings().minimumProfit();
        notification.recordMinimumProfitAtEvaluation(minimum);
        if (profit.amount().compareTo(minimum.amount()) < 0) {
            notification.calculate(profit);
            return NotificationCalculatedEvent.builder()
                    .notification(notification)
                    .profit(profit)
                    .createdAt(createdAt)
                    .build();
        }
        if (!deliveryTargetAvailable) {
            notification.fail(List.of("모의 전달 대상이 없습니다."));
            return NotificationFailedEvent.builder()
                    .notification(notification)
                    .createdAt(createdAt)
                    .build();
        }
        notification.calculate(profit);
        notification.satisfy();
        return NotificationCalculatedEvent.builder()
                .notification(notification)
                .profit(profit)
                .createdAt(createdAt)
                .build();
    }
}
