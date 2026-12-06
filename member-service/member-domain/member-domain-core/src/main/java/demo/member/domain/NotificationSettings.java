package demo.member.domain;

import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;

public record NotificationSettings(boolean subscribed, MembershipGrade grade, Money minimumProfit) {
    public NotificationSettings {
        if (minimumProfit.amount().signum() < 0) {
            throw new IllegalArgumentException("최소 수익 기준은 음수일 수 없습니다.");
        }
    }
}
