package demo.integration.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Builder;

@Accessors(fluent = true)
public final class Integration extends AggregateRoot<IntegrationId> {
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
    private final IntegrationLine line;
    @Getter
    private final Instant observedAt;
    @Getter
    private final Instant validUntil;
    @Getter
    private final Instant createdAt;
    @Getter
    private IntegrationStatus status;
    private final List<String> failures;

    @Builder
    public Integration(final IntegrationId id, final ProductId productId, final ObservationId observationId,
                       final long revision, final ProductMarketId market, final TradeType tradeType,
                       final IntegrationLine line, final Instant observedAt, final Instant validUntil,
                       final Instant createdAt, final IntegrationStatus status, final List<String> failures) {
        super(id);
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

    @Builder
    public record Draft(ProductId productId, ObservationId observationId, long revision,
                        ProductMarketId market, TradeType tradeType, IntegrationLine.Draft line,
                        Instant observedAt, Instant validUntil) {
        public Integration initialize(final Instant now) {
            return new Integration(new IntegrationId(UUID.randomUUID()), productId, observationId, revision,
                    market, tradeType, line.initialize(), observedAt, validUntil, now, IntegrationStatus.PENDING, List.of());
        }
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
