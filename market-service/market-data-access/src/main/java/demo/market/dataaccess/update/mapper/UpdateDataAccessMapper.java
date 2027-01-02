package demo.market.dataaccess.update.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.market.dataaccess.update.entity.ItemHistoryEntity;
import demo.market.dataaccess.update.entity.UpdateEntity;
import demo.market.dataaccess.update.entity.UpdateItemEmbeddable;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Update;
import demo.market.domain.valueobject.ItemHistoryId;
import demo.market.domain.valueobject.UpdateId;
import demo.market.domain.valueobject.UpdateItem;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public final class UpdateDataAccessMapper {
    public UpdateEntity toEntity(final Update update) {
        final UpdateItem item = update.item();
        final List<ItemHistoryEntity> histories =
                update.histories()
                        .stream()
                        .map(
                                history ->
                                        ItemHistoryEntity.builder()
                                                .id(history.id().value())
                                                .itemId(history.itemId().value())
                                                .previousUpdateId(
                                                        history.previousUpdateId().value())
                                                .price(history.price().amount())
                                                .revision(history.revision())
                                                .collectedAt(history.period().collectedAt())
                                                .validUntil(history.period().validUntil())
                                                .active(history.active())
                                                .build())
                        .toList();
        return UpdateEntity.builder().id(update.updateId().value()).replacementId(update.replacementId().value())
                .productId(update.productId().value()).marketCode(update.marketCode()).revision(update.revision())
                .collectedAt(update.period().collectedAt()).validUntil(update.period().validUntil())
                .item(new UpdateItemEmbeddable(item.itemId().value(), item.tradeType(), item.price().amount()))
                .histories(histories).failureMessages(update.failureMessages()).createdAt(update.createdAt())
                .confirmedAt(update.confirmedAt()).status(update.resolvedStatus()).build();
    }

    public Update toDomain(final UpdateEntity entity) {
        final UpdateItemEmbeddable item = entity.item();
        final List<ItemHistory> histories =
                entity.histories()
                        .stream()
                        .map(
                                history ->
                                        ItemHistory.builder()
                                                .id(new ItemHistoryId(history.id()))
                                                .itemId(new ItemId(history.itemId()))
                                                .previousUpdateId(
                                                        new UpdateId(history.previousUpdateId()))
                                                .price(new Money(history.price()))
                                                .revision(history.revision())
                                                .period(new PriceValidityPeriod(
                                                        history.collectedAt(), history.validUntil()))
                                                .active(history.active())
                                                .build())
                        .toList();
        return Update.builder()
                .id(new UpdateId(entity.id()))
                .replacementId(new ReplacementId(entity.replacementId()))
                .productId(new ProductId(entity.productId()))
                .marketCode(entity.marketCode())
                .revision(entity.revision())
                .period(new PriceValidityPeriod(entity.collectedAt(), entity.validUntil()))
                .item(
                        UpdateItem.builder()
                                .itemId(new ItemId(item.itemId()))
                                .tradeType(item.tradeType())
                                .price(new Money(item.price()))
                                .build())
                .histories(histories)
                .failureMessages(entity.failureMessages())
                .createdAt(entity.createdAt())
                .confirmedAt(entity.confirmedAt())
                .status(entity.status())
                .build();
    }
}
