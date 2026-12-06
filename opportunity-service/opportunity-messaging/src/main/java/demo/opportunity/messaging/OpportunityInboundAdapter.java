package demo.opportunity.messaging;

import demo.opportunity.messaging.exception.OpportunityMessagingException;
import java.util.UUID;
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
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityInboundAdapter {
    private final OpportunityMessageListener listener;

    public void receiveContribution(final MessageEnvelope<OpportunityMessages.ContributionRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new OpportunityMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final ContributionRequest payload = message.payload();
        listener.createContribution(new OpportunityMessageListener.ContributionRequest(message.flowId(),
                sagaId,
                new IntegrationId(payload.integrationId()), new ProductId(payload.productId()),
                new ObservationId(payload.observationId()), payload.revision(),
                new ProductMarketId(payload.marketCode(), payload.marketProductCode()), new CatalogEntryId(payload.entryId()),
                payload.sellingPrice() == null ? null : new Money(payload.sellingPrice()),
                payload.buyingPrice() == null ? null : new Money(payload.buyingPrice()),
                payload.authorityAt(), payload.integratedAt(), payload.validUntil()));
    }

    public void receiveCancellation(final MessageEnvelope<OpportunityMessages.CancellationRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new OpportunityMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        listener.cancelContribution(new OpportunityMessageListener.CancellationRequest(
                message.flowId(), sagaId,
                new IntegrationId(message.payload().integrationId())));
    }

    public void receiveRelease(final MessageEnvelope<OpportunityMessages.ReleaseRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new OpportunityMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        listener.releaseProfits(new OpportunityMessageListener.ReleaseRequest(
                message.flowId(), sagaId,
                new IntegrationId(message.payload().integrationId())));
    }
}
