package demo.member.domain;

import demo.common.domain.Money;
import java.util.Objects;

public record NotificationSettings(boolean subscribed, int gradeLevel, Money minimumProfit) {
    public NotificationSettings {
        Objects.requireNonNull(minimumProfit);
        if (gradeLevel < 0 || gradeLevel > 2 || minimumProfit.amount().signum() < 0) {
            throw new IllegalArgumentException("회원 등급과 최소 수익 기준을 확인하세요.");
        }
    }
}
