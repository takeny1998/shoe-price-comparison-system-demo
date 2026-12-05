package demo.integration.domain.entity;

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

public final class Integration {
    private IntegrationId id;
    private final ProductId productId;
    private final ObservationId observationId;
    private final long revision;
    private final ProductMarketId market;
    private final TradeType tradeType;
    private IntegrationLine line;
    private final Instant observedAt;
    private final Instant validUntil;
    private Instant createdAt;
    private IntegrationStatus status;
    private final List<String> failures;

    public Integration(final IntegrationId id, final ProductId productId, final ObservationId observationId,
                       final long revision, final ProductMarketId market, final TradeType tradeType,
                       final IntegrationLine line, final Instant observedAt, final Instant validUntil,
                       final Instant createdAt, final IntegrationStatus status, final List<String> failures) {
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

    public IntegrationId id() { return id; }
    public ProductId productId() { return productId; }
    public ObservationId observationId() { return observationId; }
    public long revision() { return revision; }
    public ProductMarketId market() { return market; }
    public TradeType tradeType() { return tradeType; }
    public IntegrationLine line() { return line; }
    public Instant observedAt() { return observedAt; }
    public Instant validUntil() { return validUntil; }
    public Instant createdAt() { return createdAt; }
    public IntegrationStatus status() { return status; }
    public List<String> failures() { return List.copyOf(failures); }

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
