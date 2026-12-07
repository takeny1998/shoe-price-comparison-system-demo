package demo.catalog.application.outbox.model.product;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import lombok.Builder;

@Builder
public record InterpretationPayload(ProductId productId, ObservationId observationId,
                             CatalogEntryId target, Instant changedAt) {}
