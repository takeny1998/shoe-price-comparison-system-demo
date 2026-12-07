package demo.product.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import demo.product.domain.valueobject.IntegrationAcceptanceId;

import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;

@Accessors(fluent = true)
public final class IntegrationApproval extends AggregateRoot<IntegrationAcceptanceId> {
    @Getter
    private final IntegrationId integrationId;
    @Getter
    private final ProductId productId;
    @Getter
    private final ObservationId observationId;
    @Getter
    private final long revision;
    @Getter
    private IntegrationApprovalStatus status;
    @Getter
    private final Instant createdAt;

    @Builder
    public IntegrationApproval(final IntegrationAcceptanceId id, final IntegrationId integrationId,
                               final ProductId productId, final ObservationId observationId, final long revision,
                               final IntegrationApprovalStatus status, final Instant createdAt) {
        super(id);
        this.integrationId = integrationId;
        this.productId = productId;
        this.observationId = observationId;
        this.revision = revision;
        this.status = status;
        this.createdAt = createdAt;
    }

    public static IntegrationApproval create(final IntegrationId integrationId, final ProductId productId,
                                             final ObservationId observationId, final long revision,
                                             final IntegrationApprovalStatus status, final Instant now) {
        return new IntegrationApproval(new IntegrationAcceptanceId(UUID.randomUUID()), integrationId, productId, observationId,
                revision, status, now);
    }

    public void updateStatus(final IntegrationApprovalStatus next) {
        status = next;
    }
}
