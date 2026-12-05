package demo.product.domain.entity;

import demo.common.domain.IntegrationId;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.product.domain.valueobject.IntegrationApprovalStatus;
import java.time.Instant;
import java.util.UUID;

public final class IntegrationApproval {
    private final UUID id;
    private final IntegrationId integrationId;
    private final ProductId productId;
    private final ObservationId observationId;
    private final long revision;
    private IntegrationApprovalStatus status;
    private final Instant createdAt;

    public IntegrationApproval(final UUID id, final IntegrationId integrationId, final ProductId productId,
                               final ObservationId observationId, final long revision,
                               final IntegrationApprovalStatus status, final Instant createdAt) {
        this.id = id;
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
        return new IntegrationApproval(UUID.randomUUID(), integrationId, productId, observationId,
                revision, status, now);
    }

    public UUID id() { return id; }
    public IntegrationId integrationId() { return integrationId; }
    public ProductId productId() { return productId; }
    public ObservationId observationId() { return observationId; }
    public long revision() { return revision; }
    public IntegrationApprovalStatus status() { return status; }
    public Instant createdAt() { return createdAt; }

    public void updateStatus(final IntegrationApprovalStatus next) {
        status = next;
    }
}
