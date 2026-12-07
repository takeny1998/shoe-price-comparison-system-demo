package demo.member.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import demo.member.domain.valueobject.NotificationId;

import demo.member.domain.valueobject.NotificationStatus;

import demo.member.domain.exception.NotificationDomainException;
import java.util.Optional;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;

@Accessors(fluent = true)
public final class Notification extends AggregateRoot<NotificationId> {
    @Getter
    private final MemberId memberId;
    @Getter
    private final UUID profitId;
    @Getter
    private NotificationStatus status;
    @Getter
    private Optional<Money> minimumAtEvaluation;
    @Getter
    private Optional<Money> profit;
    @Getter
    private final Instant createdAt;
    @Getter
    private List<String> failures;

    @Builder
    public Notification(final NotificationId id, final MemberId memberId, final UUID profitId, final NotificationStatus status,
                        final Optional<Money> minimumAtEvaluation, final Optional<Money> profit, final Instant createdAt,
                        final List<String> failures) {
        super(id);
        this.memberId = memberId;
        this.profitId = profitId;
        this.status = status;
        this.minimumAtEvaluation = minimumAtEvaluation;
        this.profit = profit;
        this.createdAt = createdAt;
        this.failures = List.copyOf(failures);
    }

    @Builder
    public record Draft(MemberId memberId, UUID profitId) {
        public Notification initialize(final Instant now) {
            return new Notification(new NotificationId(UUID.randomUUID()), memberId, profitId, NotificationStatus.PENDING,
                    Optional.empty(), Optional.empty(), now, List.of());
        }
    }

    public void recordMinimumProfitAtEvaluation(final Money minimum) {
        requirePending();
        if (minimum.amount().signum() < 0) {
            throw new NotificationDomainException("최소 수익 기준은 음수일 수 없습니다.");
        }
        minimumAtEvaluation = Optional.of(minimum);
    }

    public void calculate(final Money amount) {
        requirePending();
        profit = Optional.of(amount);
        status = NotificationStatus.CALCULATED;
    }

    public void satisfy() {
        if (status != NotificationStatus.CALCULATED) {
            throw new NotificationDomainException("계산 완료된 알림만 전달 적격으로 전환할 수 있습니다.");
        }
        status = NotificationStatus.SATISFIED;
    }

    public void fail(final List<String> reasons) {
        requirePending();
        if (reasons.isEmpty() || reasons.stream().anyMatch(String::isBlank)) {
            throw new NotificationDomainException("알림 실패 사유를 한 건 이상 입력해야 하며, 공백 사유는 허용되지 않습니다.");
        }
        failures = List.copyOf(reasons);
        status = NotificationStatus.FAILED;
    }

    private void requirePending() {
        if (status != NotificationStatus.PENDING) {
            throw new NotificationDomainException("평가 대기 중인 알림만 변경할 수 있습니다. 상태=" + status);
        }
    }
}
