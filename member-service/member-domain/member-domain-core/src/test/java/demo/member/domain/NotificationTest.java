package demo.member.domain;

import demo.member.domain.valueobject.NotificationStatus;

import demo.member.domain.entity.Notification;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.member.domain.exception.NotificationDomainException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class NotificationTest {
    private final Notification notification = Notification.builder().memberId(new MemberId(UUID.randomUUID()))
            .profitId(UUID.randomUUID()).minimumAtEvaluation(Optional.empty()).profit(Optional.empty())
            .failures(List.of()).build();

    @BeforeEach
    void initialize() {
        notification.initialize(Instant.EPOCH);
    }
    private final Money amount = new Money(BigDecimal.TEN);

    @Test
    void onlyAllowsQualificationAfterCalculationAndKeepsCompletedEvaluation() {
        assertThrows(NotificationDomainException.class, notification::satisfy);
        assertEquals(NotificationStatus.PENDING, notification.status());
        assertTrue(notification.profit().isEmpty());
        assertThrows(NotificationDomainException.class,
                () -> notification.recordMinimumProfitAtEvaluation(new Money(BigDecimal.ONE.negate())));

        notification.recordMinimumProfitAtEvaluation(amount);
        notification.calculate(amount);
        assertThrows(NotificationDomainException.class, () -> notification.calculate(new Money(BigDecimal.ONE)));
        assertThrows(NotificationDomainException.class, () -> notification.fail(List.of("늦은 실패")));
        assertThrows(NotificationDomainException.class, () -> notification.recordMinimumProfitAtEvaluation(amount));
        notification.satisfy();
        assertEquals(NotificationStatus.SATISFIED, notification.status());
        assertEquals(amount, notification.profit().orElseThrow());
    }

    @Test
    void requiresNonblankFailureReasonsBeforeChangingState() {
        assertThrows(NotificationDomainException.class, () -> notification.fail(List.of()));
        assertThrows(NotificationDomainException.class, () -> notification.fail(List.of("정상 사유", " ")));
        assertEquals(NotificationStatus.PENDING, notification.status());
        assertTrue(notification.failures().isEmpty());

        notification.fail(List.of("견적 실패"));
        assertEquals(NotificationStatus.FAILED, notification.status());
        assertEquals(List.of("견적 실패"), notification.failures());
        assertThrows(NotificationDomainException.class, () -> notification.calculate(amount));
    }
}
