package demo.opportunity.domain.entity;

import demo.common.domain.valueobject.Money;
import demo.opportunity.domain.valueobject.ProfitId;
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
import org.jspecify.annotations.Nullable;
import demo.opportunity.domain.exception.OpportunityDomainException;

@Accessors(fluent = true)
public final class Contribution extends AggregateRoot<@Nullable ContributionId> {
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
    private Optional<Instant> releasedAt;
    private @Nullable Instant createdAt;

    @Builder
    public Contribution(final @Nullable ContributionId id, final IntegrationId integrationId, final ProductId productId,
                        final ObservationId observationId, final long revision, final ProductMarketId marketId,
                        final Instant authorityAt, final Instant integratedAt, final Instant validUntil,
                        final ContributionLine line, final List<OpportunityHistory> histories,
                        final @Nullable ContributionStatus status, final Optional<Instant> releasedAt,
                        final @Nullable Instant createdAt) {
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

    public void initialize(final Instant createdAt) {
        setId(new ContributionId(UUID.randomUUID()));
        this.createdAt = createdAt;
    }

    public ContributionId contributionId() {
        return Optional.ofNullable(id()).orElseThrow(
                () -> new OpportunityDomainException("초기화된 기여의 ID가 필요합니다."));
    }

    public Instant createdAt() {
        return Optional.ofNullable(createdAt).orElseThrow(
                () -> new OpportunityDomainException("기여의 생성 시각이 확정되지 않았습니다."));
    }

    public ContributionStatus resolvedStatus() {
        return Optional.ofNullable(status).orElseThrow(
                () -> new OpportunityDomainException("기여 결과가 확정되지 않았습니다."));
    }

    public void constructHistories(final List<Opportunity> changed, final Instant createdAt) {
        final ContributionId id = contributionId();
        histories = changed.stream()
                .map(opportunity -> opportunity.constructHistory(id, createdAt))
                .toList();
    }

    public void updateStatus(final ContributionStatus next) {
        status = next;
    }

    public Profit constructProfit(final Opportunity selling, final Opportunity buying,
                                 final Opportunity.State sellingState, final Opportunity.State buyingState,
                                 final Money sellingPrice, final Money buyingPrice,
                                 final Money amount, final Instant createdAt) {
        return Profit.builder()
                .id(new ProfitId(UUID.randomUUID()))
                .entryId(selling.entryId())
                .sellingMarketId(selling.marketId())
                .buyingMarketId(buying.marketId())
                .sellingProductId(sellingState.productId())
                .buyingProductId(buyingState.productId())
                .sellingObservationId(sellingState.observationId())
                .buyingObservationId(buyingState.observationId())
                .sellingPrice(sellingPrice)
                .buyingPrice(buyingPrice)
                .amount(amount)
                .createdAt(createdAt)
                .build();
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
