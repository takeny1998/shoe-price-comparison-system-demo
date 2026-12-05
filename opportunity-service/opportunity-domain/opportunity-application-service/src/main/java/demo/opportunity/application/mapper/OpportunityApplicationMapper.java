package demo.opportunity.application.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.ports.input.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitView;
import demo.opportunity.application.ports.input.ProfitQueryHandler.Side;
import demo.opportunity.application.ports.output.message.OpportunityOutbox.ContributionResponse;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.event.ContributionFailedEvent;
import demo.opportunity.domain.valueobject.ContributionLine;

import java.util.List;
import java.util.UUID;

public final class OpportunityApplicationMapper {
    public Contribution toContribution(ContributionRequest request) {
        var line = new ContributionLine(new CatalogEntryId(request.entryId()),
                request.sellingPrice() == null ? null : new Money(request.sellingPrice()),
                request.buyingPrice() == null ? null : new Money(request.buyingPrice()),
                request.observedAt(), request.validUntil());
        return new Contribution(null, new IntegrationId(request.integrationId()), new ObservationId(request.observationId()),
                new ProductMarketId(request.marketCode(), request.marketProductCode()), request.revision(),
                request.observedAt(), request.integratedAt(), request.validUntil(), List.of(line), List.of(),
                List.of(), null, null, null);
    }

    public ContributionResponse toResponse(UUID sagaId, ContributionEvent result) {
        Contribution contribution = result.contribution();
        List<String> reasons = result instanceof ContributionFailedEvent failed ? failed.failureMessages() : List.<String>of();
        return new ContributionResponse(sagaId, contribution.integrationId().value(), contribution.status().name(), reasons);
    }

    public ProfitView toPublication(Profit profit, Side buy, Side sell) {
        return new ProfitView(profit.id().value(), profit.entryId().value(), buy, sell, profit.amount().amount(),
                profit.createdAt());
    }
}
