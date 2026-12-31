package demo.replacement.domain.entity;

import demo.common.domain.entity.AggregateRoot;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.replacement.domain.valueobject.ReplacementStatus;

import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Accessors(fluent = true)
public final class Replacement extends AggregateRoot<@Nullable ReplacementId> {
    @Getter
    private final ProductId productId;

    @Getter
    private final CollectionId collectionId;

    @Getter
    private final long revision;

    @Getter
    private final String marketCode;

    @Getter
    private final TradeType tradeType;

    @Getter
    private final ItemId itemId;

    @Getter
    private final Money price;

    @Getter
    private final PriceValidityPeriod period;

    private @Nullable Instant createdAt;

    private @Nullable ReplacementStatus status;

    private final List<String> failureMessages;

    @Builder
    public Replacement(
            final @Nullable ReplacementId id,
            final ProductId productId,
            final CollectionId collectionId,
            final long revision,
            final String marketCode,
            final TradeType tradeType,
            final ItemId itemId,
            final Money price,
            final PriceValidityPeriod period,
            final @Nullable Instant createdAt,
            final @Nullable ReplacementStatus status,
            final List<String> failureMessages) {
        super(id);
        this.productId = productId;
        this.collectionId = collectionId;
        this.revision = revision;
        this.marketCode = marketCode;
        this.tradeType = tradeType;
        this.itemId = itemId;
        this.price = price;
        this.period = period;
        this.createdAt = createdAt;
        this.status = status;
        this.failureMessages = new ArrayList<>(failureMessages);
    }

    public List<String> failureMessages() { return List.copyOf(failureMessages); }

    public void initialize(final Instant createdAt) {
        setId(new ReplacementId(UUID.randomUUID()));
        status = ReplacementStatus.PENDING;
        this.createdAt = createdAt;
    }

    public ReplacementId replacementId() {
        final ReplacementId current = id();
        if (current == null) {
            throw new ReplacementDomainException("초기화된 교체 회차의 ID가 필요합니다.");
        }

        return current;
    }

    public Instant createdAt() {
        final Instant current = createdAt;
        if (current == null) {
            throw new ReplacementDomainException("교체 회차의 생성 시각이 확정되지 않았습니다.");
        }

        return current;
    }

    public ReplacementStatus status() {
        final ReplacementStatus current = status;
        if (current == null) {
            throw new ReplacementDomainException("교체 회차의 상태가 초기화되지 않았습니다.");
        }

        return current;
    }

    public List<String> validate() {
        final List<String> reasons = new ArrayList<>();
        if (id() != null) {
            reasons.add("초기화 전 교체 ID가 없어야 합니다.");
        }

        if (createdAt != null) {
            reasons.add("초기화 전 생성 시각이 없어야 합니다.");
        }

        if (status != null) {
            reasons.add("초기화 전 교체 상태가 없어야 합니다.");
        }

        if (!failureMessages.isEmpty()) {
            reasons.add("초기화 전 실패 사유가 없어야 합니다.");
        }

        return reasons;
    }

    public void requireSameRequest(final Replacement incoming) {
        if (!productId.equals(incoming.productId) || !collectionId.equals(incoming.collectionId)
                || revision != incoming.revision || !marketCode.equals(incoming.marketCode)
                || tradeType != incoming.tradeType || !itemId.equals(incoming.itemId)
                || !price.equals(incoming.price) || !period.equals(incoming.period)) {
            throw new ReplacementDomainException("같은 흐름 ID에 최초 교체 요청과 다른 내용이 도착했습니다.");
        }
    }

    public void validateTransitionTo(final ReplacementStatus next) {
        final boolean allowed = switch (status()) {
            case PENDING -> next == ReplacementStatus.UPDATED || next == ReplacementStatus.CANCELLED;
            case UPDATED -> next == ReplacementStatus.APPROVED || next == ReplacementStatus.CANCELLING;
            case CANCELLING -> next == ReplacementStatus.CANCELLED;
            case APPROVED, CANCELLED -> false;
        };
        if (!allowed) {
            throw new ReplacementDomainException("허용되지 않는 교체 상태 전이입니다.");
        }
    }

    public void updateStatus(final ReplacementStatus next) {
        status = next;
    }

    public void updateFailures(final List<String> reasons) {
        failureMessages.addAll(reasons);
    }
}
