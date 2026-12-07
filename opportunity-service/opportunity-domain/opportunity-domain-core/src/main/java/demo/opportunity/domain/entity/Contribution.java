package demo.opportunity.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import demo.opportunity.domain.event.ContributionReleasedEvent;

import java.util.Optional;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.common.domain.valueobject.ContributionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;

@Accessors(fluent = true)
public final class Contribution extends AggregateRoot<ContributionId> {
    @Getter
    private final IntegrationId integrationId;
    @Getter
    private final ProductId productId;
    @Getter
    private final ObservationId observationId;
    @Getter
    private final long revision;
    @Getter
    private final ProductMarketId marketId;
    @Getter
    private final Instant authorityAt;
    @Getter
    private final Instant integratedAt;
    @Getter
    private final Instant validUntil;
    @Getter
    private final ContributionLine line;
    @Getter
    private List<OpportunityHistory> histories;
    @Getter
    private ContributionStatus status;
    @Getter
    private Optional<Instant> releasedAt;
    @Getter
    private final Instant createdAt;

    @Builder
    public Contribution(final ContributionId id, final IntegrationId integrationId, final ProductId productId,
                        final ObservationId observationId, final long revision, final ProductMarketId marketId,
                        final Instant authorityAt, final Instant integratedAt, final Instant validUntil,
                        final ContributionLine line, final List<OpportunityHistory> histories,
                        final ContributionStatus status, final Optional<Instant> releasedAt, final Instant createdAt) {
        super(id);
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

    @Builder
    public record Draft(IntegrationId integrationId, ObservationId observationId, long revision,
                        ProductMarketId marketId, Instant integratedAt, ContributionLine line) {
        public Contribution initialize(final ContributionStatus status, final Instant now) {
            return new Contribution(new ContributionId(UUID.randomUUID()), integrationId, line.productId(),
                    observationId, revision, marketId, line.authorityAt(), integratedAt, line.validUntil(), line,
                    List.of(), status, Optional.empty(), now);
        }
    }

    public void bindHistories(final List<OpportunityHistory> captured) {
        histories = List.copyOf(captured);
    }

    public void updateStatus(final ContributionStatus next) {
        status = next;
    }

    public ContributionReleasedEvent releaseProfits(final List<Profit> profits, final Instant evaluatedAt) {
        releasedAt = Optional.of(evaluatedAt);
        return ContributionReleasedEvent.builder()
                .contribution(this)
                .profits(profits)
                .evaluatedAt(evaluatedAt)
                .build();
    }
}
