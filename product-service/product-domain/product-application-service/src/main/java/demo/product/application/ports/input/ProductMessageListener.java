package demo.product.application.ports.input;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public interface ProductMessageListener {
    void approveIntegration(ApprovalRequest request);

    void cancelIntegration(ApprovalRequest request);

    void calculateProfit(ProfitCalculationRequest request);

    void onReintegrationRequest(ReintegrationRequest request);

    record ApprovalRequest(UUID flowId, UUID sagaId, IntegrationId integrationId,
                           ObservationId observationId, long revision) {}

    record ReintegrationRequest(UUID eventId, UUID flowId, ProductId productId, ObservationId observationId,
                                 CatalogEntryId catalogEntryId, Instant changedAt) {
        public ReintegrationRequest {
            Objects.requireNonNull(catalogEntryId);
        }
    }

    record ProfitCalculationRequest(UUID flowId, UUID sagaId, UUID profitId, MemberId memberId,
                                    ProductId buyingProductId, ObservationId buyingObservationId,
                                    ProductId sellingProductId, ObservationId sellingObservationId,
                                    Money buyingPrice, Money sellingPrice, MembershipGrade grade) {
        public ProfitCalculationRequest {
            Objects.requireNonNull(grade);
        }

        public ProfitCalculationRequest(final UUID flowId, final UUID sagaId, final UUID profitId,
                                        final MemberId memberId, final ProductId buyingProductId,
                                        final ObservationId buyingObservationId, final ProductId sellingProductId,
                                        final ObservationId sellingObservationId, final Money buyingPrice,
                                        final Money sellingPrice, final int gradeLevel) {
            this(flowId, sagaId, profitId, memberId, buyingProductId, buyingObservationId, sellingProductId,
                    sellingObservationId, buyingPrice, sellingPrice, MembershipGrade.fromLevel(gradeLevel));
        }
    }
}
