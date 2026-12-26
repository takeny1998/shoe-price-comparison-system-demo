package demo.integration.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import demo.integration.domain.exception.IntegrationDomainException;

@Accessors(fluent = true)
public final class Integration extends AggregateRoot<@Nullable ReplacementId> {
    @Getter
    private final ProductId productId;
    @Getter
    private final CollectionId observationId;
    @Getter
    private final long revision;
    @Getter
    private final String marketCode;
    @Getter
    private final TradeType tradeType;
    @Getter
    private final IntegrationLine line;
    @Getter
    private final Instant observedAt;
    @Getter
    private final Instant validUntil;
    private @Nullable Instant createdAt;
    private @Nullable IntegrationStatus status;
    private final List<String> failures;

    @Builder
    public Integration(final @Nullable ReplacementId id, final ProductId productId, final CollectionId observationId,
                       final long revision, final String marketCode, final TradeType tradeType,
                       final IntegrationLine line, final Instant observedAt, final Instant validUntil,
                       final @Nullable Instant createdAt, final @Nullable IntegrationStatus status, final List<String> failures) {
        super(id);
        this.productId = productId;
        this.observationId = observationId;
        this.revision = revision;
        this.marketCode = marketCode;
        this.tradeType = tradeType;
        this.line = line;
        this.observedAt = observedAt;
        this.validUntil = validUntil;
        this.createdAt = createdAt;
        this.status = status;
        this.failures = new ArrayList<>(failures);
    }

    public List<String> failures() { return List.copyOf(failures); }

    public void initialize(final Instant createdAt) {
        setId(new ReplacementId(UUID.randomUUID()));
        status = IntegrationStatus.PENDING;
        this.createdAt = createdAt;
        line.initialize();
    }

    public ReplacementId integrationId() {
        return Optional.ofNullable(id()).orElseThrow(
                () -> new IntegrationDomainException("초기화된 통합 회차의 ID가 필요합니다."));
    }

    public Instant createdAt() {
        return Optional.ofNullable(createdAt).orElseThrow(
                () -> new IntegrationDomainException("통합 회차의 생성 시각이 확정되지 않았습니다."));
    }

    public IntegrationStatus status() {
        return Optional.ofNullable(status).orElseThrow(
                () -> new IntegrationDomainException("통합 회차의 상태가 초기화되지 않았습니다."));
    }

    public void contribute() {
        status = IntegrationStatus.CONTRIBUTED;
    }

    public void approve() {
        status = IntegrationStatus.APPROVED;
    }

    public void initCancellation(final List<String> reasons) {
        status = IntegrationStatus.CANCELLING;
        reasons.stream().filter(reason -> !reason.isBlank()).forEach(failures::add);
    }

    public void cancel(final List<String> reasons) {
        status = IntegrationStatus.CANCELLED;
        reasons.stream().filter(reason -> !reason.isBlank()).forEach(failures::add);
    }
}
