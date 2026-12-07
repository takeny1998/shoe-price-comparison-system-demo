package demo.product.domain;

import lombok.Builder;
import java.util.Optional;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.event.ObservationCreatedEvent;
import demo.product.domain.event.ProfitCalculationEvent;
import demo.product.domain.event.IntegrationApprovalEvent;

public interface ProductDomainService {
    ObservationCreatedEvent acceptCollection(Product product, Observation observation, Optional<Observation> current);

    IntegrationApprovalEvent acceptIntegration(Product product, Observation observation, IncomingIntegration incoming);

    IntegrationApprovalEvent cancelIntegration(IntegrationApproval approval);

    ProfitCalculationEvent calculateProfit(Optional<Money> buyingPrice, Optional<Money> sellingPrice, MembershipGrade grade);

    Money calculateBuyingPrice(Money basePrice, MembershipGrade grade);

    @Builder
    record IncomingIntegration(IntegrationId integrationId, ObservationId observationId, long revision) {}

}
