package demo.opportunity.domain.entity;

import java.util.Objects;
import org.jspecify.annotations.Nullable;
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
    private @Nullable ContributionId id;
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
    private @Nullable ContributionStatus status;
    @Getter
    private @Nullable Instant releasedAt;
    @Getter
    private @Nullable Instant createdAt;

    public Contribution(final @Nullable ContributionId id, final IntegrationId integrationId, final ProductId productId,
                        final ObservationId observationId, final long revision, final ProductMarketId marketId,
                        final Instant authorityAt, final Instant integratedAt, final Instant validUntil,
                        final ContributionLine line, final List<OpportunityHistory> histories,
                        final @Nullable ContributionStatus status, final @Nullable Instant releasedAt, final @Nullable Instant createdAt) {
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

    public ContributionId id() {
        return Objects.requireNonNull(id, "Contribution.id 초기화가 필요합니다.");
    }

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
