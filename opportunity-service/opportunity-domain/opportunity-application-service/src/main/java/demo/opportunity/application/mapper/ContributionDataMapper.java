package demo.opportunity.application.mapper;

import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionEvent;
import java.util.Optional;
import java.util.UUID;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.domain.entity.Contribution.Draft;
import demo.opportunity.domain.valueobject.ContributionLine;

public final class ContributionDataMapper {
    public ContributionResponse toResponse(final UUID flowId, final UUID sagaId, final ContributionEvent event) {
        final Contribution contribution = event.contribution();
        return new ContributionResponse(UUID.randomUUID(), flowId, sagaId, contribution.integrationId(),
                contribution.id(), contribution.status(), event.failureMessages());
    }

    public Draft toDraft(final ContributionRequest request) {
        final ContributionLine line = new ContributionLine(request.productId(), request.entryId(),
                Optional.ofNullable(request.sellingPrice()), Optional.ofNullable(request.buyingPrice()),
                request.authorityAt(), request.validUntil());
        return new Draft(request.integrationId(), request.observationId(), request.revision(),
                request.marketId(), request.integratedAt(), line);
    }
}
