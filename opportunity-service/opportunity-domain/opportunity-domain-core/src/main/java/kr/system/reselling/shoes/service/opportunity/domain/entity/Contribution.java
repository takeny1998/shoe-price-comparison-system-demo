package kr.system.reselling.shoes.service.opportunity.domain.entity;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionLine;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionReleasedEvent;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Getter
@SuperBuilder
public class Contribution extends AggregateRoot<ContributionId> {

    private @NonNull IntegrationId integrationId;

    private @NonNull ObservationId observationId;

    private @NonNull ProductMarketId marketId;

    private long revision;

    private @NonNull Instant authorityAt;

    private @NonNull Instant integratedAt;

    private @NonNull Instant validUntil;

    @Builder.Default
    private @NonNull List<ContributionLine> lines = List.of();

    @Builder.Default
    private @NonNull List<OpportunityHistory> histories = List.of();

    @Builder.Default
    private @NonNull List<Profit> profits = List.of();

    private @Nullable ContributionStatus status;

    private @Nullable Instant releasedAt;

    private @Nullable Instant createdAt;

    public void initialize(final @NonNull Instant createdAt) {
        setId(new ContributionId(UUID.randomUUID()));
        this.createdAt = createdAt;
        this.lines = List.copyOf(getLines());
    }

    public void updateStatus(final @NonNull ContributionStatus status) {
        this.status = status;
    }

    public void bindHistories(final @NonNull List<OpportunityHistory> histories) {
        this.histories = List.copyOf(histories);
    }

    public @NonNull ContributionReleasedEvent releaseProfits(
            final @NonNull List<Profit> profits, final @NonNull Instant evaluatedAt) {
        final ContributionReleasedEvent event = new ContributionReleasedEvent(this, profits, evaluatedAt);
        updateReleasedAt(evaluatedAt);
        return event;
    }

    public void updateReleasedAt(final @NonNull Instant releasedAt) {
        this.releasedAt = releasedAt;
    }

    public @NonNull List<ContributionLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public @NonNull List<OpportunityHistory> getHistories() {
        return Collections.unmodifiableList(histories);
    }

    public @NonNull List<Profit> getProfits() {
        return Collections.unmodifiableList(profits);
    }
}
