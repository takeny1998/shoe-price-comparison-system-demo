package demo.member.domain;

import java.util.Optional;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Accessors(fluent = true)
public final class Notification {
    @Getter
    private final UUID id;
    @Getter
    private final MemberId memberId;
    @Getter
    private final UUID profitId;
    @Getter
    private Status status;
    @Getter
    private Optional<Money> minimumAtEvaluation;
    @Getter
    private Optional<Money> profit;
    @Getter
    private final Instant createdAt;
    @Getter
    private List<String> failures;

    public Notification(final UUID id, final MemberId memberId, final UUID profitId, final Status status,
                        final Optional<Money> minimumAtEvaluation, final Optional<Money> profit, final Instant createdAt,
                        final List<String> failures) {
        this.id = id;
        this.memberId = memberId;
        this.profitId = profitId;
        this.status = status;
        this.minimumAtEvaluation = minimumAtEvaluation;
        this.profit = profit;
        this.createdAt = createdAt;
        this.failures = List.copyOf(failures);
    }

    public static Notification create(final MemberId memberId, final UUID profitId, final Instant now) {
        return new Notification(UUID.randomUUID(), memberId, profitId, Status.PENDING,
                Optional.empty(), Optional.empty(), now, List.of());
    }

    public void recordMinimumProfitAtEvaluation(final Money minimum) {
        minimumAtEvaluation = Optional.of(minimum);
    }

    public void calculate(final Money amount) {
        profit = Optional.of(amount);
        status = Status.CALCULATED;
    }

    public void satisfy() {
        status = Status.SATISFIED;
    }

    public void fail(final List<String> reasons) {
        failures = List.copyOf(reasons);
        status = Status.FAILED;
    }

    public enum Status {
        PENDING, CALCULATED, SATISFIED, FAILED
    }
}
