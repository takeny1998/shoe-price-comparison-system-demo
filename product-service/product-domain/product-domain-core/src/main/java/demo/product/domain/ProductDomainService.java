package demo.product.domain;

import java.util.Optional;
import demo.common.domain.IntegrationId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import java.time.Instant;
import demo.product.domain.event.IntegrationApprovalEvent;

public interface ProductDomainService {
    Observation acceptCollection(Product product, Optional<Observation> current, ObservationId observationId,
                                 Money price, Instant observedAt, Instant validUntil);

    IntegrationApprovalEvent acceptIntegration(Product product, Observation observation, IncomingIntegration incoming);

    IntegrationApprovalEvent cancelIntegration(IntegrationApproval approval);

    Money calculateProfit(Money buyingPrice, Money sellingPrice, MembershipGrade grade);

    Money calculateBuyingPrice(Money basePrice, MembershipGrade grade);

    record IncomingIntegration(IntegrationId integrationId, ObservationId observationId, long revision) {}

}
