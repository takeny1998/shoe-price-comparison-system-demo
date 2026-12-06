package demo.integration.domain.entity;

import java.util.Objects;
import org.jspecify.annotations.Nullable;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.IntegrationId;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Accessors(fluent = true)
public final class Integration {
    private @Nullable IntegrationId id;
    @Getter
    private final ProductId productId;
    @Getter
    private final ObservationId observationId;
    @Getter
    private final long revision;
    @Getter
    private final ProductMarketId market;
    @Getter
    private final TradeType tradeType;
    @Getter
    private IntegrationLine line;
    @Getter
    private final Instant observedAt;
    @Getter
    private final Instant validUntil;
    private @Nullable Instant createdAt;
    @Getter
    private @Nullable IntegrationStatus status;
    private final List<String> failures;

    public Integration(final @Nullable IntegrationId id, final ProductId productId, final ObservationId observationId,
                       final long revision, final ProductMarketId market, final TradeType tradeType,
                       final IntegrationLine line, final Instant observedAt, final Instant validUntil,
                       final @Nullable Instant createdAt, final @Nullable IntegrationStatus status, final List<String> failures) {
        this.id = id;
        this.productId = productId;
        this.observationId = observationId;
        this.revision = revision;
        this.market = market;
        this.tradeType = tradeType;
        this.line = line;
        this.observedAt = observedAt;
        this.validUntil = validUntil;
        this.createdAt = createdAt;
        this.status = status;
        this.failures = new ArrayList<>(failures);
    }

    public List<String> failures() { return List.copyOf(failures); }

    public IntegrationId id() {
        return Objects.requireNonNull(id, "Integration.id 초기화가 필요합니다.");
    }

    public Instant createdAt() {
        return Objects.requireNonNull(createdAt, "Integration.createdAt 초기화가 필요합니다.");
    }

    public void initialize(final Instant now) {
        id = new IntegrationId(UUID.randomUUID());
        line = line.initialize();
        createdAt = now;
        status = IntegrationStatus.PENDING;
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
