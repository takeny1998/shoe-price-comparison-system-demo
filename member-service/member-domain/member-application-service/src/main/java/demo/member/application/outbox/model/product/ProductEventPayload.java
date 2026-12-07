package demo.member.application.outbox.model.product;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ProductEventPayload(UUID flowId, UUID profitId, MemberId memberId, ProductId buyingProductId,
                                  ObservationId buyingObservationId, ProductId sellingProductId,
                                  ObservationId sellingObservationId, Money buyingPrice, Money sellingPrice,
                                  MembershipGrade grade) {}
