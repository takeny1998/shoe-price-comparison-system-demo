package demo.integration.application.outbox.model;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

public record IntegrationRequestOutboxMessage<P extends IntegrationRequestOutboxMessage.Payload>(UUID messageId, UUID sagaId, UUID flowId, P payload) {
    public <T extends Payload> IntegrationRequestOutboxMessage<T> withPayload(final T value) {
        return new IntegrationRequestOutboxMessage<>(messageId, sagaId, flowId, value);
    }

    public sealed interface Payload permits Contribution, Approval, Cancellation, Release {}

    @Builder
    public record Contribution(IntegrationId integrationId, ProductId productId, ObservationId observationId,
                        long revision, ProductMarketId market, CatalogEntryId entry, Optional<Money> sellingPrice,
                        Optional<Money> buyingPrice, Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}

    @Builder
    public record Approval(IntegrationId integrationId, ObservationId observationId, long revision) implements Payload {}

    public record Cancellation(IntegrationId integrationId) implements Payload {}

    public record Release(IntegrationId integrationId) implements Payload {}
}
