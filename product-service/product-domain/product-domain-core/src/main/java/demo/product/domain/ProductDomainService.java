package demo.product.domain;

import org.jspecify.annotations.Nullable;
import demo.common.domain.IntegrationId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import java.time.Instant;
import java.util.List;

public interface ProductDomainService {
    Observation acceptCollection(Product product, @Nullable Observation current, ObservationId observationId,
                                 Money price, Instant observedAt, Instant validUntil);

    ApprovalResult acceptIntegration(Product product, Observation observation, IncomingIntegration incoming);

    ApprovalResult cancelIntegration(IntegrationApproval approval);

    Money calculateProfit(Money buyingPrice, Money sellingPrice, MembershipGrade grade);

    Money calculateBuyingPrice(Money basePrice, MembershipGrade grade);

    record IncomingIntegration(IntegrationId integrationId, ObservationId observationId, long revision) {}

    record ApprovalResult(IntegrationApproval approval, List<String> failures) {
        public ApprovalResult {
            failures = List.copyOf(failures);
        }
    }
}
