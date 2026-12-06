package demo.product.application.ports.input.message.listener;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.UUID;

public interface ProductMessageListener {
    void approveIntegration(ApprovalRequest request);

    void cancelIntegration(ApprovalRequest request);

    void calculateProfit(ProfitCalculationRequest request);

    void onReintegrationRequest(ReintegrationRequest request);

    record ApprovalRequest(UUID flowId, UUID sagaId, IntegrationId integrationId,
                           ObservationId observationId, long revision) {}

    record ReintegrationRequest(UUID eventId, UUID flowId, ProductId productId, ObservationId observationId,
                                 CatalogEntryId catalogEntryId, Instant changedAt) {}
}
