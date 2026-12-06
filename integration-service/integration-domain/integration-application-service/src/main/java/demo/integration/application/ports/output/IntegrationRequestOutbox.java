package demo.integration.application.ports.output;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationRequestOutbox {
    List<Transmission> pending();

    void markPublished(UUID messageId);

    record Transmission(UUID messageId, UUID sagaId, UUID flowId, Payload payload) {}

    sealed interface Payload permits Contribution, Approval, Cancellation, Release {}

    record Contribution(IntegrationId integrationId, ProductId productId, ObservationId observationId,
                        long revision, ProductMarketId market, CatalogEntryId entry, Optional<Money> sellingPrice,
                        Optional<Money> buyingPrice, Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}

    record Approval(IntegrationId integrationId, ObservationId observationId, long revision) implements Payload {}

    record Cancellation(IntegrationId integrationId) implements Payload {}

    record Release(IntegrationId integrationId) implements Payload {}
}
