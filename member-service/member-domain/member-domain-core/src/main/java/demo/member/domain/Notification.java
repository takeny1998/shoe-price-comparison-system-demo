package demo.member.domain;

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
    private UUID id;
    @Getter
    private final MemberId memberId;
    @Getter
    private final UUID profitId;
    @Getter
    private Status status;
    @Getter
    private Money minimumAtEvaluation;
    @Getter
    private Money profit;
    @Getter
    private Instant createdAt;
    @Getter
    private List<String> failures;

    public Notification(final UUID id, final MemberId memberId, final UUID profitId, final Status status,
                        final Money minimumAtEvaluation, final Money profit, final Instant createdAt,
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

    public void initialize(final Instant now) {
        id = UUID.randomUUID();
        createdAt = now;
        status = Status.PENDING;
    }

    public void initializeFailed(final Instant now, final List<String> reasons) {
        initialize(now);
        fail(reasons);
    }

    public void recordMinimumProfitAtEvaluation(final Money minimum) {
        minimumAtEvaluation = minimum;
    }

    public void calculate(final Money amount) {
        profit = amount;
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
