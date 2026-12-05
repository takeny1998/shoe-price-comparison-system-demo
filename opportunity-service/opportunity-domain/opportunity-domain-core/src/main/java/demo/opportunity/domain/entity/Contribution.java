package demo.opportunity.domain.entity;

import demo.common.domain.IntegrationId;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.opportunity.domain.valueobject.ContributionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class Contribution {
    private ContributionId id;
    private final IntegrationId integrationId;
    private final ProductId productId;
    private final ObservationId observationId;
    private final long revision;
    private final ProductMarketId marketId;
    private final Instant authorityAt;
    private final Instant integratedAt;
    private final Instant validUntil;
    private final ContributionLine line;
    private List<OpportunityHistory> histories;
    private ContributionStatus status;
    private Instant releasedAt;
    private Instant createdAt;

    public Contribution(final ContributionId id, final IntegrationId integrationId, final ProductId productId,
                        final ObservationId observationId, final long revision, final ProductMarketId marketId,
                        final Instant authorityAt, final Instant integratedAt, final Instant validUntil,
                        final ContributionLine line, final List<OpportunityHistory> histories,
                        final ContributionStatus status, final Instant releasedAt, final Instant createdAt) {
        this.id = id;
        this.integrationId = integrationId;
        this.productId = productId;
        this.observationId = observationId;
        this.revision = revision;
        this.marketId = marketId;
        this.authorityAt = authorityAt;
        this.integratedAt = integratedAt;
        this.validUntil = validUntil;
        this.line = line;
        this.histories = List.copyOf(histories);
        this.status = status;
        this.releasedAt = releasedAt;
        this.createdAt = createdAt;
    }

    public ContributionId id() { return id; }
    public IntegrationId integrationId() { return integrationId; }
    public ProductId productId() { return productId; }
    public ObservationId observationId() { return observationId; }
    public long revision() { return revision; }
    public ProductMarketId marketId() { return marketId; }
    public Instant authorityAt() { return authorityAt; }
    public Instant integratedAt() { return integratedAt; }
    public Instant validUntil() { return validUntil; }
    public ContributionLine line() { return line; }
    public List<OpportunityHistory> histories() { return histories; }
    public ContributionStatus status() { return status; }
    public Instant releasedAt() { return releasedAt; }
    public Instant createdAt() { return createdAt; }

    public void initialize(final Instant now) {
        id = new ContributionId(UUID.randomUUID());
        createdAt = now;
    }

    public void bindHistories(final List<OpportunityHistory> captured) {
        histories = List.copyOf(captured);
    }

    public void updateStatus(final ContributionStatus next) {
        status = next;
    }

    public ContributionReleasedEvent releaseProfits(final List<Profit> profits, final Instant evaluatedAt) {
        releasedAt = evaluatedAt;
        return new ContributionReleasedEvent(this, profits, evaluatedAt);
    }

    public record ContributionReleasedEvent(Contribution contribution, List<Profit> profits, Instant evaluatedAt) {
        public ContributionReleasedEvent {
            profits = List.copyOf(profits);
        }
    }
}
