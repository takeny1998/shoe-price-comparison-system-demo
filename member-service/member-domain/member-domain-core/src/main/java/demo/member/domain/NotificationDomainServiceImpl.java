package demo.member.domain;

import org.jspecify.annotations.Nullable;
import lombok.RequiredArgsConstructor;

import demo.common.domain.Money;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public final class NotificationDomainServiceImpl implements NotificationDomainService {
    private final Clock clock;

    @Override
    public Notification createNotification(final Notification notification, final @Nullable Member member, final @Nullable Money profit,
                                           final List<String> calculationFailures, final boolean deliveryTargetAvailable) {
        final Instant now = clock.instant();
        if (!calculationFailures.isEmpty()) {
            notification.initializeFailed(now, calculationFailures);
            return notification;
        }
        notification.initialize(now);
        if (member == null) {
            notification.fail(List.of("알림 대상 회원이 없습니다."));
            return notification;
        }
        if (!member.settings().subscribed()) {
            notification.fail(List.of("알림 구독이 비활성 상태입니다."));
            return notification;
        }
        if (profit == null || !profit.isPositive()) {
            notification.fail(List.of("양수 수익 후보가 없습니다."));
            return notification;
        }
        final Money minimum = member.settings().minimumProfit();
        notification.recordMinimumProfitAtEvaluation(minimum);
        if (profit.amount().compareTo(minimum.amount()) < 0) {
            notification.calculate(profit);
            return notification;
        }
        if (!deliveryTargetAvailable) {
            notification.fail(List.of("모의 전달 대상이 없습니다."));
            return notification;
        }
        notification.calculate(profit);
        notification.satisfy();
        return notification;
    }
}
