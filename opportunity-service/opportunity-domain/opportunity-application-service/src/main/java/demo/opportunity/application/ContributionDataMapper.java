package demo.opportunity.application;

import demo.opportunity.application.ports.input.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.valueobject.ContributionLine;
import java.util.List;

final class ContributionDataMapper {
    Contribution toContribution(final ContributionRequest request) {
        final ContributionLine line = new ContributionLine(request.productId(), request.entryId(), request.sellingPrice(), request.buyingPrice(),
                request.authorityAt(), request.validUntil());
        return new Contribution(null, request.integrationId(), request.productId(), request.observationId(),
                request.revision(), request.marketId(), request.authorityAt(), request.integratedAt(),
                request.validUntil(), line, List.of(), null, null, null);
    }
}
