package demo.market.domain.entity;

import demo.common.domain.entity.AggregateRoot;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.exception.MarketDomainException;
import demo.market.domain.valueobject.UpdateId;
import demo.market.domain.valueobject.UpdateItem;

import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Accessors(fluent = true)
public final class Update extends AggregateRoot<@Nullable UpdateId> {
    private final ReplacementId replacementId;

    private final ProductId productId;

    private final String marketCode;

    private final long revision;

    private final PriceValidityPeriod period;

    private final UpdateItem item;

    private List<ItemHistory> histories;

    private List<String> failureMessages;

    private @Nullable Instant createdAt;

    private @Nullable Instant confirmedAt;

    private @Nullable UpdateStatus status;

    @Builder
    public Update(
            final @Nullable UpdateId id,
            final ReplacementId replacementId,
            final ProductId productId,
            final String marketCode,
            final long revision,
            final PriceValidityPeriod period,
            final UpdateItem item,
            final List<ItemHistory> histories,
            final List<String> failureMessages,
            final @Nullable Instant createdAt,
            final @Nullable Instant confirmedAt,
            final @Nullable UpdateStatus status) {
        super(id);
        this.replacementId = replacementId;
        this.productId = productId;
        this.marketCode = marketCode;
        this.revision = revision;
        this.period = period;
        this.item = item;
        this.histories = List.copyOf(histories);
        this.failureMessages = List.copyOf(failureMessages);
        this.createdAt = createdAt;
        this.confirmedAt = confirmedAt;
        this.status = status;
    }

    public List<String> validate() {
        final List<String> failures = new ArrayList<>();
        if (id() != null) {
            failures.add("초기화 전 변경 ID가 없어야 합니다.");
        }

        if (createdAt != null) {
            failures.add("초기화 전 생성 시각이 없어야 합니다.");
        }

        if (confirmedAt != null) {
            failures.add("초기화 전 확정 시각이 없어야 합니다.");
        }

        if (status != null) {
            failures.add("초기화 전 변경 상태가 없어야 합니다.");
        }

        if (!histories.isEmpty()) {
            failures.add("초기화 전 변경 이력이 없어야 합니다.");
        }

        if (!failureMessages.isEmpty()) {
            failures.add("초기화 전 실패 사유가 없어야 합니다.");
        }

        return failures;
    }

    public void initialize(final Instant now) {
        setId(new UpdateId(UUID.randomUUID()));
        createdAt = now;
    }

    public UpdateId updateId() {
        final UpdateId current = id();
        if (current == null) {
            throw new MarketDomainException("초기화된 변경 ID가 필요합니다.");
        }

        return current;
    }

    public Instant createdAt() {
        final Instant current = createdAt;
        if (current == null) {
            throw new MarketDomainException("변경 생성 시각이 필요합니다.");
        }

        return current;
    }

    public UpdateStatus resolvedStatus() {
        final UpdateStatus current = status;
        if (current == null) {
            throw new MarketDomainException("변경 결과 상태가 필요합니다.");
        }

        return current;
    }

    public void complete(final List<ItemHistory> previousItems) {
        histories = List.copyOf(previousItems);
        status = UpdateStatus.COMPLETED;
    }

    public void fail(final List<String> failures) {
        failureMessages = List.copyOf(failures);
        status = UpdateStatus.FAILED;
    }

    public void cancel() {
        status = UpdateStatus.CANCELLED;
    }

    public void confirm(final Instant now) {
        confirmedAt = now;
    }
}
