package demo.product.domain.entity;

import java.time.Instant;
import demo.product.domain.valueobject.IntegrationAcceptanceId;
import demo.product.domain.entity.IntegrationApproval;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.entity.AggregateRoot;

import java.util.Optional;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import java.util.UUID;
import lombok.Builder;
import org.jspecify.annotations.Nullable;
import demo.product.domain.exception.ProductDomainException;

@Accessors(fluent = true)
public final class Product extends AggregateRoot<@Nullable ProductId> {
    @Getter
    private final ProductMarketId market;
    @Getter
    private final TradeType tradeType;
    @Getter
    private Optional<ObservationId> currentObservationId;

    @Builder
    public Product(final @Nullable ProductId id, final ProductMarketId market, final TradeType tradeType,
                   final Optional<ObservationId> currentObservationId) {
        super(id);
        this.market = market;
        this.tradeType = tradeType;
        this.currentObservationId = currentObservationId;
    }

    public IntegrationApproval constructApproval(
            final Observation observation, final IntegrationId integrationId, final long revision,
            final IntegrationApprovalStatus status, final Instant createdAt) {
        return IntegrationApproval.builder()
                .id(new IntegrationAcceptanceId(UUID.randomUUID()))
                .integrationId(integrationId)
                .productId(productId())
                .observationId(observation.id())
                .revision(revision)
                .status(status)
                .createdAt(createdAt)
                .build();
    }

    public void initialize() {
        setId(new ProductId(UUID.randomUUID()));
    }

    public ProductId productId() {
        return Optional.ofNullable(id()).orElseThrow(
                () -> new ProductDomainException("초기화된 상품의 ID가 필요합니다."));
    }

    public void changeCurrentObservation(final ObservationId id) {
        currentObservationId = Optional.of(id);
    }

    public boolean isCurrent(final ObservationId id) {
        return currentObservationId.filter(id::equals).isPresent();
    }
}
