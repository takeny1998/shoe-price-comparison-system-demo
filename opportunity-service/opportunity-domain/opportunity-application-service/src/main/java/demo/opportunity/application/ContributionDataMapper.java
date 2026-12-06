package demo.opportunity.application;

import java.util.Optional;
import demo.opportunity.application.ports.input.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.domain.entity.Contribution.Draft;
import demo.opportunity.domain.valueobject.ContributionLine;

final class ContributionDataMapper {
    Draft toDraft(final ContributionRequest request) {
        final ContributionLine line = new ContributionLine(request.productId(), request.entryId(),
                Optional.ofNullable(request.sellingPrice()), Optional.ofNullable(request.buyingPrice()),
                request.authorityAt(), request.validUntil());
        return new Draft(request.integrationId(), request.observationId(), request.revision(),
                request.marketId(), request.integratedAt(), line);
    }
}
