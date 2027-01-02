package demo.replacement.application.mapper;

import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.replacement.application.outbox.model.collection.ReplacementApprovalEventPayload;
import demo.replacement.application.outbox.model.market.UpdateCancellationEventPayload;
import demo.replacement.application.outbox.model.market.UpdateConfirmEventPayload;
import demo.replacement.application.outbox.model.market.UpdateEventPayload;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.CreationRequest;
import demo.replacement.application.ports.input.service.ReplacementApplicationService.ReplacementResult;
import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.event.ReplacementApprovedEvent;
import demo.replacement.domain.event.ReplacementCancellationStartedEvent;
import demo.replacement.domain.event.ReplacementCreatedEvent;
import demo.replacement.domain.event.ReplacementUpdatedEvent;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public final class ReplacementDataMapper {
    public ReplacementResult toFindResult(final Replacement replacement) {
        return ReplacementResult.builder()
                .id(replacement.replacementId())
                .status(replacement.status())
                .failures(replacement.failureMessages())
                .build();
    }

    public Replacement toReplacement(final CreationRequest request) {
        return Replacement.builder()
                .failureMessages(List.of())
                .productId(request.productId())
                .collectionId(request.collectionId())
                .revision(request.revision())
                .marketCode(request.marketCode())
                .tradeType(request.tradeType())
                .itemId(request.itemId())
                .price(new Money(request.price()))
                .period(new PriceValidityPeriod(request.collectedAt(), request.validUntil()))
                .build();
    }

    public UpdateEventPayload toUpdate(final ReplacementCreatedEvent event) {
        final Replacement replacement = event.replacement();
        return UpdateEventPayload.builder()
                .replacementId(replacement.replacementId().value())
                .productId(replacement.productId().value())
                .itemId(replacement.itemId().value())
                .marketCode(replacement.marketCode())
                .tradeType(replacement.tradeType())
                .price(replacement.price().amount())
                .revision(replacement.revision())
                .collectedAt(replacement.period().collectedAt())
                .validUntil(replacement.period().validUntil())
                .build();
    }

    public ReplacementApprovalEventPayload toApproval(final ReplacementUpdatedEvent event) {
        final Replacement replacement = event.replacement();
        return ReplacementApprovalEventPayload.builder()
                .replacementId(replacement.replacementId().value())
                .collectionId(replacement.collectionId().value())
                .revision(replacement.revision())
                .build();
    }

    public UpdateCancellationEventPayload toCancellation(final ReplacementCancellationStartedEvent event) {
        return new UpdateCancellationEventPayload(event.replacement().replacementId().value());
    }

    public UpdateConfirmEventPayload toConfirm(final ReplacementApprovedEvent event) {
        return new UpdateConfirmEventPayload(event.replacement().replacementId().value());
    }
}
