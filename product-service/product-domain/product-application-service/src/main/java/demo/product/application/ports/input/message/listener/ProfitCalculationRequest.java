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
import lombok.Builder;

@Builder
public record ProfitCalculationRequest(UUID flowId, UUID sagaId, UUID profitId, MemberId memberId,
                                ProductId buyingProductId, ObservationId buyingObservationId,
                                ProductId sellingProductId, ObservationId sellingObservationId,
                                Money buyingPrice, Money sellingPrice,
                                @Min(0) @Max(2) int gradeLevel) {}
