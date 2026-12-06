package demo.integration.application.ports.output;

import org.jspecify.annotations.Nullable;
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
    Optional<Saga> findSaga(UUID sagaId);

    void commit(Integration integration, Saga saga, List<Transmission> messages);

    List<Transmission> pending();

    void markPublished(UUID messageId);

    enum SagaStatus {
        STARTED, PROCESSING, COMPENSATING, COMPLETED, CANCELLED
    }

    record Saga(UUID sagaId, UUID flowId, IntegrationId integrationId, @Nullable UUID contributionId,
                SagaStatus contribution, @Nullable SagaStatus approval) {}

    record Transmission(UUID messageId, UUID sagaId, UUID flowId, Payload payload) {}

    sealed interface Payload permits Contribution, Approval, Cancellation, Release {}

    record Contribution(IntegrationId integrationId, ProductId productId, ObservationId observationId,
                        long revision, ProductMarketId market, CatalogEntryId entry, @Nullable Money sellingPrice,
                        @Nullable Money buyingPrice, Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}

    record Approval(IntegrationId integrationId, ObservationId observationId, long revision) implements Payload {}

    record Cancellation(IntegrationId integrationId) implements Payload {}

    record Release(IntegrationId integrationId) implements Payload {}
}
