package demo.opportunity.messaging.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.OpportunityMessages.ContributionRequest;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import java.util.UUID;

public final class ContributionMessagingDataMapper {
    public OpportunityMessageListener.ContributionRequest toContributionRequest(final MessageEnvelope<OpportunityMessages.ContributionRequest> message, final UUID sagaId) {
        final ContributionRequest payload = message.payload();
        return new OpportunityMessageListener.ContributionRequest(message.flowId(),
                sagaId,
                new IntegrationId(payload.integrationId()), new ProductId(payload.productId()),
                new ObservationId(payload.observationId()), payload.revision(),
                new ProductMarketId(payload.marketCode(), payload.marketProductCode()), new CatalogEntryId(payload.entryId()),
                payload.sellingPrice() == null ? null : new Money(payload.sellingPrice()),
                payload.buyingPrice() == null ? null : new Money(payload.buyingPrice()),
                payload.authorityAt(), payload.integratedAt(), payload.validUntil());
    }

    public OpportunityMessageListener.CancellationRequest toCancellationRequest(final MessageEnvelope<OpportunityMessages.CancellationRequest> message, final UUID sagaId) {
        return new OpportunityMessageListener.CancellationRequest(
                message.flowId(), sagaId,
                new IntegrationId(message.payload().integrationId()));
    }
}
