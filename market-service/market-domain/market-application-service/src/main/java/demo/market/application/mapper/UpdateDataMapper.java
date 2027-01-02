package demo.market.application.mapper;

import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.application.outbox.model.replacement.UpdateResponseEventPayload;
import demo.market.application.ports.input.message.listener.MarketMessageListener.UpdateRequest;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Update;
import demo.market.domain.event.UpdateEvent;
import demo.market.domain.event.UpdateFailedEvent;
import demo.market.domain.valueobject.UpdateId;
import demo.market.domain.valueobject.UpdateItem;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public final class UpdateDataMapper {
    public UpdateResponseEventPayload toResponsePayload(final UpdateEvent event) {
        final Update update = event.update();
        if (event instanceof UpdateFailedEvent failed) {
            final UpdateId id = failed.updateId();
            return UpdateResponseEventPayload.builder().replacementId(update.replacementId().value())
                    .updateId(id == null ? null : id.value()).status(UpdateStatus.FAILED)
                    .failures(event.failureMessages()).build();
        }

        return UpdateResponseEventPayload.builder().replacementId(update.replacementId().value())
                .updateId(update.updateId().value()).status(update.resolvedStatus())
                .failures(event.failureMessages()).build();
    }

    public Update toUpdate(final UpdateRequest request) {
        return Update.builder()
                .replacementId(request.replacementId())
                .productId(request.productId())
                .marketCode(request.marketCode())
                .revision(request.revision())
                .period(new PriceValidityPeriod(request.collectedAt(), request.validUntil()))
                .item(
                        UpdateItem.builder()
                                .itemId(request.itemId())
                                .tradeType(request.tradeType())
                                .price(new Money(request.price()))
                                .build())
                .histories(List.of())
                .failureMessages(List.of())
                .build();
    }

    public List<UpdateId> activePredecessorIds(final Update update) {
        return update.histories()
                .stream()
                .filter(ItemHistory::active)
                .map(ItemHistory::previousUpdateId)
                .distinct()
                .toList();
    }
}
