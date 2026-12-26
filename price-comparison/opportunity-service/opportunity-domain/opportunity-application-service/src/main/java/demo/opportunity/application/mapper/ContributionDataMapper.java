package demo.opportunity.application.mapper;

import demo.opportunity.domain.entity.Opportunity;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.opportunity.application.outbox.model.replacement.UpdateResponseEventPayload;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.valueobject.ContributionLine;
import java.util.Optional;
import java.util.List;

public final class ContributionDataMapper {
    public UpdateResponseEventPayload toResponsePayload(final ContributionEvent event) {
        final Contribution contribution = event.contribution();
        return UpdateResponseEventPayload.builder()
                .replacementId(contribution.integrationId().value())
                .updateId(contribution.contributionId().value())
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
                .sellingPrice(request.tradeType() == TradeType.SELLING ? Optional.of(request.price()) : Optional.empty())
                .buyingPrice(request.tradeType() == TradeType.BUYING ? Optional.of(request.price()) : Optional.empty())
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
                .revision(request.revision())
                .marketCode(request.marketCode())
                .line(line)
                .build();
    }
}
