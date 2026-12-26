package demo.opportunity.application.mapper;

import demo.opportunity.domain.entity.Opportunity;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.opportunity.application.outbox.model.integration.ContributionEventPayload;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.valueobject.ContributionLine;
import java.util.Optional;
import java.util.List;

public final class ContributionDataMapper {
    public ContributionEventPayload toResponsePayload(final ContributionEvent event) {
        final Contribution contribution = event.contribution();
        return ContributionEventPayload.builder()
                .integrationId(contribution.integrationId())
                .contributionId(contribution.contributionId())
                .status(contribution.resolvedStatus())
                .failures(event.failureMessages())
                .build();
    }

    public Opportunity toOpportunityCandidate(final ProductId productId, final String marketCode, final ItemId entryId) {
        return Opportunity.builder()
                .productId(productId)
                .marketCode(marketCode)
                .entryId(entryId)
                .state(Optional.empty())
                .build();
    }

    public Contribution toContribution(final ContributionRequest request) {
        final ContributionLine line = ContributionLine.builder()
                .productId(request.productId())
                .catalogEntryId(request.entryId())
                .sellingPrice(Optional.ofNullable(request.sellingPrice()))
                .buyingPrice(Optional.ofNullable(request.buyingPrice()))
                .authorityAt(request.authorityAt())
                .validUntil(request.validUntil())
                .build();
        return Contribution.builder()
                .productId(line.productId())
                .authorityAt(line.authorityAt())
                .validUntil(line.validUntil())
                .histories(List.of())
                .releasedAt(Optional.empty())
                .integrationId(request.integrationId())
                .observationId(request.observationId())
                .revision(request.revision())
                .marketCode(request.marketCode())
                .integratedAt(request.integratedAt())
                .line(line)
                .build();
    }
}
