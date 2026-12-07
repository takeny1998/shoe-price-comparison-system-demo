package demo.opportunity.messaging.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.OpportunityMessages.ContributionRequest;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import java.util.UUID;

public final class ContributionMessagingDataMapper {
    public OpportunityMessageListener.ContributionRequest toContributionRequest(final OpportunityMessages.ContributionRequest payload, final UUID flowId, final UUID sagaId) {
        return OpportunityMessageListener.ContributionRequest.builder()
                .flowId(flowId)
                .sagaId(sagaId)
                .integrationId(new IntegrationId(payload.integrationId()))
                .productId(new ProductId(payload.productId()))
                .observationId(new ObservationId(payload.observationId()))
                .revision(payload.revision())
                .marketId(new ProductMarketId(payload.marketCode(), payload.marketProductCode()))
                .entryId(new CatalogEntryId(payload.entryId()))
                .sellingPrice(payload.sellingPrice() == null ? null : new Money(payload.sellingPrice()))
                .buyingPrice(payload.buyingPrice() == null ? null : new Money(payload.buyingPrice()))
                .authorityAt(payload.authorityAt())
                .integratedAt(payload.integratedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public OpportunityMessageListener.CancellationRequest toCancellationRequest(final UUID integrationId, final UUID flowId, final UUID sagaId) {
        return OpportunityMessageListener.CancellationRequest.builder()
                .flowId(flowId)
                .sagaId(sagaId)
                .integrationId(new IntegrationId(integrationId))
                .build();
    }
}
