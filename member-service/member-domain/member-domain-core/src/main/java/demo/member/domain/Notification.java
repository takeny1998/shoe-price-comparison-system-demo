package demo.member.domain;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class Notification {
    private UUID id;
    private final MemberId memberId;
    private final UUID profitId;
    private Status status;
    private Money minimumAtEvaluation;
    private Money profit;
    private Instant createdAt;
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

    public UUID id() { return id; }
    public MemberId memberId() { return memberId; }
    public UUID profitId() { return profitId; }
    public Status status() { return status; }
    public Money minimumAtEvaluation() { return minimumAtEvaluation; }
    public Money profit() { return profit; }
    public Instant createdAt() { return createdAt; }
    public List<String> failures() { return failures; }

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
