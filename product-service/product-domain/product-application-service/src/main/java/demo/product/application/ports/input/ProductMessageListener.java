package demo.product.application.ports.input;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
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

    record ProfitCalculationRequest(UUID flowId, UUID sagaId, UUID profitId, MemberId memberId,
                                    ProductId buyingProductId, ObservationId buyingObservationId,
                                    ProductId sellingProductId, ObservationId sellingObservationId,
                                    Money buyingPrice, Money sellingPrice,
                                    @Min(0) @Max(2) int gradeLevel) {}
}
