package demo.product.application.outbox.model.integration;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record IntegrationOutboxMessage<P extends IntegrationOutboxMessage.Payload>(
        UUID messageId, UUID flowId, Optional<UUID> sagaId, Type type, P payload) {
    public enum Type { OBSERVATION_FLOW_NAME, INTEGRATION_SAGA_NAME }

    public <T extends Payload> IntegrationOutboxMessage<T> withPayload(final Class<T> payloadType) {
        return new IntegrationOutboxMessage<>(messageId, flowId, sagaId, type, payloadType.cast(payload));
    }

    public sealed interface Payload permits IntegrationRequest, ApprovalResponse {}

    @Builder
    public record IntegrationRequest(UUID flowId, ProductId productId, ObservationId observationId, long revision,
                              CatalogEntryId catalogEntryId, ProductMarketId market, TradeType tradeType,
                              Money price, Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}

    @Builder
    public record ApprovalResponse(UUID flowId, UUID sagaId, IntegrationId integrationId,
                            IntegrationApprovalStatus status, boolean cancellation, List<String> failures) implements Payload {
        public ApprovalResponse {
            failures = List.copyOf(failures);
        }
    }
}
