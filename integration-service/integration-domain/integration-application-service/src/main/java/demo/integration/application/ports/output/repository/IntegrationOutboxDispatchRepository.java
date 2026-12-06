package demo.integration.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutboxDispatchRepository {
    List<Transmission<?>> findByOutboxStatus(OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);

    record Transmission<P extends Payload>(UUID messageId, UUID sagaId, UUID flowId, P payload) {
        public <T extends Payload> Transmission<T> withPayload(final T value) {
            return new Transmission<>(messageId, sagaId, flowId, value);
        }
    }

    sealed interface Payload permits Contribution, Approval, Cancellation, Release {}

    record Contribution(IntegrationId integrationId, ProductId productId, ObservationId observationId,
                        long revision, ProductMarketId market, CatalogEntryId entry, Optional<Money> sellingPrice,
                        Optional<Money> buyingPrice, Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}

    record Approval(IntegrationId integrationId, ObservationId observationId, long revision) implements Payload {}

    record Cancellation(IntegrationId integrationId) implements Payload {}

    record Release(IntegrationId integrationId) implements Payload {}
}
