package demo.member.domain.valueobject;

import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import lombok.Builder;

@Builder
public record NotificationSettings(boolean subscribed, MembershipGrade grade, Money minimumProfit) {
    public NotificationSettings {
        if (minimumProfit.amount().signum() < 0) {
            throw new IllegalArgumentException("최소 수익 기준은 음수일 수 없습니다.");
        }
    }
}
