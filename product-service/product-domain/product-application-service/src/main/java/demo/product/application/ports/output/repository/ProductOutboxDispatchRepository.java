package demo.product.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductOutboxDispatchRepository {
    List<Transmission<?>> findByOutboxStatus(OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);

    record Transmission<P extends Payload>(UUID messageId, UUID flowId, Optional<UUID> sagaId, P payload) {
        public <T extends Payload> Transmission<T> withPayload(final T value) {
            return new Transmission<>(messageId, flowId, sagaId, value);
        }
    }

    sealed interface Payload permits IntegrationRequest, ApprovalResponse, ProfitResponse {}

    record IntegrationRequest(UUID flowId, ProductId productId, ObservationId observationId, long revision,
                              CatalogEntryId catalogEntryId, ProductMarketId market, TradeType tradeType,
                              Money price, Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}

    record ApprovalResponse(UUID flowId, UUID sagaId, IntegrationId integrationId,
                            IntegrationApprovalStatus status, boolean cancellation, List<String> failures) implements Payload {
        public ApprovalResponse {
            failures = List.copyOf(failures);
        }
    }

    record ProfitResponse(UUID flowId, UUID sagaId, UUID profitId, MemberId memberId,
                          ProfitCalculationStatus status, Optional<Money> profit, List<String> failures) implements Payload {
        public ProfitResponse {
            failures = List.copyOf(failures);
        }
    }
}
