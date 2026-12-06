package demo.member.domain;

import demo.common.domain.MemberId;
import java.util.UUID;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

import demo.common.domain.Money;
import java.time.Clock;
import java.util.List;

@RequiredArgsConstructor
public final class NotificationDomainServiceImpl implements NotificationDomainService {
    private final Clock clock;

    @Override
    public NotificationEvaluatedEvent createNotification(final MemberId memberId, final UUID profitId,
                                                         final Optional<Member> member, final Optional<Money> calculatedProfit,
                                                         final List<String> calculationFailures, final boolean deliveryTargetAvailable) {
        final Notification notification = Notification.create(memberId, profitId, clock.instant());
        if (!calculationFailures.isEmpty()) {
            notification.fail(calculationFailures);
            return new NotificationEvaluatedEvent(notification, Optional.empty());
        }
        if (member.isEmpty()) {
            notification.fail(List.of("알림 대상 회원이 없습니다."));
            return new NotificationEvaluatedEvent(notification, Optional.empty());
        }
        if (!member.get().settings().subscribed()) {
            notification.fail(List.of("알림 구독이 비활성 상태입니다."));
            return new NotificationEvaluatedEvent(notification, Optional.empty());
        }
        if (calculatedProfit.isEmpty() || !calculatedProfit.get().isPositive()) {
            notification.fail(List.of("양수 수익 후보가 없습니다."));
            return new NotificationEvaluatedEvent(notification, Optional.empty());
        }
        final Money profit = calculatedProfit.get();
        final Money minimum = member.get().settings().minimumProfit();
        notification.recordMinimumProfitAtEvaluation(minimum);
        if (profit.amount().compareTo(minimum.amount()) < 0) {
            notification.calculate(profit);
            return new NotificationEvaluatedEvent(notification, Optional.empty());
        }
        if (!deliveryTargetAvailable) {
            notification.fail(List.of("모의 전달 대상이 없습니다."));
            return new NotificationEvaluatedEvent(notification, Optional.empty());
        }
        notification.calculate(profit);
        notification.satisfy();
        return new NotificationEvaluatedEvent(notification, Optional.of(profit));
    }
}
