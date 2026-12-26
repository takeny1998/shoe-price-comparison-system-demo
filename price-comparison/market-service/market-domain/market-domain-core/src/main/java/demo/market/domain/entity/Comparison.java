package demo.market.domain.entity;

import demo.common.domain.entity.AggregateRoot;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.domain.exception.MarketDomainException;
import demo.market.domain.valueobject.ComparisonId;
import demo.market.domain.valueobject.ComparisonStatus;
import demo.market.domain.valueobject.ProfitId;
import demo.market.domain.valueobject.UpdateId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jspecify.annotations.Nullable;

@Getter
@Accessors(fluent = true)
public final class Comparison extends AggregateRoot<@Nullable ComparisonId> {
    private final UpdateId updateId;
    private final List<ItemId> itemIds;
    private @Nullable Instant createdAt;
    private @Nullable ComparisonStatus status;
    private List<Profit> profits;
    private final List<String> failureMessages;

    @Builder
    public Comparison(final @Nullable ComparisonId id, final UpdateId updateId, final List<ItemId> itemIds,
                      final @Nullable Instant createdAt, final @Nullable ComparisonStatus status,
                      final List<Profit> profits, final List<String> failureMessages) {
        super(id);
        this.updateId = updateId;
        this.itemIds = List.copyOf(itemIds);
        this.createdAt = createdAt;
        this.status = status;
        this.profits = List.copyOf(profits);
        this.failureMessages = List.copyOf(failureMessages);
    }

    public List<String> validate() {
        final List<String> failures = new ArrayList<>();
        if (itemIds.isEmpty()) {
            failures.add("비교 대상은 하나 이상이어야 합니다.");
        }
        if (id() != null) {
            failures.add("초기화 전 비교 ID가 없어야 합니다.");
        }
        if (createdAt != null) {
            failures.add("초기화 전 생성 시각이 없어야 합니다.");
        }
        if (status != null) {
            failures.add("초기화 전 비교 상태가 없어야 합니다.");
        }
        if (!profits.isEmpty()) {
            failures.add("초기화 전 수익이 없어야 합니다.");
        }
        if (!failureMessages.isEmpty()) {
            failures.add("초기화 전 실패 사유가 없어야 합니다.");
        }
        return failures;
    }

    public void initialize(final Instant now) {
        setId(new ComparisonId(UUID.randomUUID()));
        createdAt = now;
    }

    public ComparisonId comparisonId() {
        final ComparisonId current = id();
        if (current == null) {
            throw new MarketDomainException("초기화된 비교 ID가 필요합니다.");
        }
        return current;
    }

    public Instant createdAt() {
        final Instant current = createdAt;
        if (current == null) {
            throw new MarketDomainException("비교 생성 시각이 필요합니다.");
        }
        return current;
    }

    public ComparisonStatus resolvedStatus() {
        final ComparisonStatus current = status;
        if (current == null) {
            throw new MarketDomainException("비교 결과 상태가 필요합니다.");
        }
        return current;
    }

    public void updateProfits(final List<Profit> next) {
        profits = List.copyOf(next);
    }

    public void updateStatus(final ComparisonStatus next) {
        status = next;
    }

    public Profit constructProfit(final Item buying, final Item selling, final Money amount) {
        return Profit.builder().id(new ProfitId(UUID.randomUUID())).itemId(buying.itemId())
                .buyingUpdateId(buying.updateId()).sellingUpdateId(selling.updateId())
                .buyingMarketCode(buying.marketCode()).sellingMarketCode(selling.marketCode())
                .buyingPrice(buying.price()).sellingPrice(selling.price()).amount(amount).build();
    }
}
