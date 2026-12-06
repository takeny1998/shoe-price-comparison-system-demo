package demo.integration.application.ports.output;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.integration.domain.entity.Integration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationWorkflowStore {
    Optional<ContributionSaga> findContributionSaga(UUID sagaId);

    Optional<ApprovalSaga> findApprovalSaga(UUID sagaId);

    void commit(Integration integration, Optional<ContributionSaga> contribution,
                Optional<ApprovalSaga> approval, List<Transmission> messages);

    List<Transmission> pending();

    void markPublished(UUID messageId);

    enum SagaStatus {
        STARTED, PROCESSING, COMPENSATING, COMPLETED, CANCELLED
    }

    record ContributionSaga(UUID sagaId, UUID flowId, IntegrationId integrationId,
                            Optional<UUID> contributionId, SagaStatus status) {}

    record ApprovalSaga(UUID sagaId, UUID flowId, IntegrationId integrationId, UUID contributionId,
                        SagaStatus status) {}

    record Transmission(UUID messageId, UUID sagaId, UUID flowId, Payload payload) {}

    sealed interface Payload permits Contribution, Approval, Cancellation, Release {}

    record Contribution(IntegrationId integrationId, ProductId productId, ObservationId observationId,
                        long revision, ProductMarketId market, CatalogEntryId entry, Optional<Money> sellingPrice,
                        Optional<Money> buyingPrice, Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}

    record Approval(IntegrationId integrationId, ObservationId observationId, long revision) implements Payload {}

    record Cancellation(IntegrationId integrationId) implements Payload {}

    record Release(IntegrationId integrationId) implements Payload {}
}
