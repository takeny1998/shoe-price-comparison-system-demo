package demo.opportunity.application.mapper;

import demo.opportunity.application.outbox.model.integration.ContributionEventPayload;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Contribution.Draft;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.valueobject.ContributionLine;
import java.util.Optional;

public final class ContributionDataMapper {
    public ContributionEventPayload toResponsePayload(final ContributionEvent event) {
        final Contribution contribution = event.contribution();
        return ContributionEventPayload.builder()
                .integrationId(contribution.integrationId())
                .contributionId(contribution.id())
                .status(contribution.status())
                .failures(event.failureMessages())
                .build();
    }

    public Draft toDraft(final ContributionRequest request) {
        final ContributionLine line = ContributionLine.builder()
                .productId(request.productId())
                .catalogEntryId(request.entryId())
                .sellingPrice(Optional.ofNullable(request.sellingPrice()))
                .buyingPrice(Optional.ofNullable(request.buyingPrice()))
                .authorityAt(request.authorityAt())
                .validUntil(request.validUntil())
                .build();
        return Draft.builder()
                .integrationId(request.integrationId())
                .observationId(request.observationId())
                .revision(request.revision())
                .marketId(request.marketId())
                .integratedAt(request.integratedAt())
                .line(line)
                .build();
    }
}
