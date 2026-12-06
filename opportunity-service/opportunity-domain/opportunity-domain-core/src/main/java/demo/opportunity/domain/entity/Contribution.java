package demo.opportunity.domain.entity;

import java.util.Optional;
import lombok.Getter;
import lombok.experimental.Accessors;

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

@Accessors(fluent = true)
public final class Contribution {
    @Getter
    private final ContributionId id;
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

    public Contribution(final ContributionId id, final IntegrationId integrationId, final ProductId productId,
                        final ObservationId observationId, final long revision, final ProductMarketId marketId,
                        final Instant authorityAt, final Instant integratedAt, final Instant validUntil,
                        final ContributionLine line, final List<OpportunityHistory> histories,
                        final ContributionStatus status, final Optional<Instant> releasedAt, final Instant createdAt) {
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

    public static Contribution create(final Draft draft, final ContributionStatus status, final Instant now) {
        return new Contribution(new ContributionId(UUID.randomUUID()), draft.integrationId(), draft.line().productId(),
                draft.observationId(), draft.revision(), draft.marketId(), draft.line().authorityAt(), draft.integratedAt(),
                draft.line().validUntil(), draft.line(), List.of(), status, Optional.empty(), now);
    }

    public record Draft(IntegrationId integrationId, ObservationId observationId, long revision,
                        ProductMarketId marketId, Instant integratedAt, ContributionLine line) {}

    public void bindHistories(final List<OpportunityHistory> captured) {
        histories = List.copyOf(captured);
    }

    public void updateStatus(final ContributionStatus next) {
        status = next;
    }

    public ContributionReleasedEvent releaseProfits(final List<Profit> profits, final Instant evaluatedAt) {
        releasedAt = Optional.of(evaluatedAt);
        return new ContributionReleasedEvent(this, profits, evaluatedAt);
    }

    public record ContributionReleasedEvent(Contribution contribution, List<Profit> profits, Instant evaluatedAt) {
        public ContributionReleasedEvent {
            profits = List.copyOf(profits);
        }
    }
}
