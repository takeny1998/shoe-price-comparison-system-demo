package demo.member.domain;

import java.util.Objects;
import org.jspecify.annotations.Nullable;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Accessors(fluent = true)
public final class Notification {
    private @Nullable UUID id;
    @Getter
    private final MemberId memberId;
    @Getter
    private final UUID profitId;
    private @Nullable Status status;
    @Getter
    private @Nullable Money minimumAtEvaluation;
    @Getter
    private @Nullable Money profit;
    private @Nullable Instant createdAt;
    @Getter
    private List<String> failures;

    public Notification(final @Nullable UUID id, final MemberId memberId, final UUID profitId, final @Nullable Status status,
                        final @Nullable Money minimumAtEvaluation, final @Nullable Money profit, final @Nullable Instant createdAt,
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

    public UUID id() {
        return Objects.requireNonNull(id, "Notification.id 초기화가 필요합니다.");
    }

    public Status status() {
        return Objects.requireNonNull(status, "Notification.status 초기화가 필요합니다.");
    }

    public Instant createdAt() {
        return Objects.requireNonNull(createdAt, "Notification.createdAt 초기화가 필요합니다.");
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
