package demo.product.application.ports.output;

import demo.common.domain.ProfitCalculationStatus;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.product.domain.valueobject.IntegrationApprovalStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductOutbox {
    void saveIntegrationRequest(IntegrationRequest request);

    Optional<Transmission> findApprovalResponse(UUID sagaId, boolean cancellation);

    void saveApprovalResponse(ApprovalResponse response);

    Optional<Transmission> findProfitResponse(UUID sagaId);

    void saveProfitResponse(ProfitResponse response);

    void queue(Transmission transmission);

    List<Transmission> pending();

    void markPublished(UUID messageId);

    record Transmission(UUID messageId, UUID flowId, Optional<UUID> sagaId, Payload payload) {}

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
