package demo.opportunity.application.outbox.model.notification;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.opportunity.domain.valueobject.ProfitId;
import lombok.Builder;

@Builder
public record NotificationEventPayload(ProfitId profitId, CatalogEntryId entryId,
                                ProductId buyingProductId, ObservationId buyingObservationId,
                                ProductId sellingProductId, ObservationId sellingObservationId,
                                Money buyingPrice, Money sellingPrice) {}
