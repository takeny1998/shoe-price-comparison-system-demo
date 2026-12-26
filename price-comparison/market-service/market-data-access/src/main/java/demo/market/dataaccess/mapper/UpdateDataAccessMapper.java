package demo.market.dataaccess.mapper;

import demo.market.dataaccess.entity.ItemHistoryEntity;
import demo.market.dataaccess.entity.UpdateEntity;
import demo.market.dataaccess.entity.UpdateItemEmbeddable;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Update;
import demo.market.domain.valueobject.UpdateItem;
import java.util.List;

public final class UpdateDataAccessMapper {
    public UpdateEntity toEntity(final Update update) {
        final UpdateItem item = update.item();
        final List<ItemHistoryEntity> histories = update.histories().stream()
                .map(history -> ItemHistoryEntity.builder().id(history.id()).itemId(history.itemId())
                        .previousUpdateId(history.previousUpdateId()).price(history.price()).revision(history.revision())
                        .collectedAt(history.collectedAt()).validUntil(history.validUntil()).active(history.active()).build())
                .toList();
        return UpdateEntity.builder().id(update.updateId()).replacementId(update.replacementId()).productId(update.productId())
                .marketCode(update.marketCode()).revision(update.revision()).collectedAt(update.collectedAt())
                .validUntil(update.validUntil()).item(new UpdateItemEmbeddable(item.itemId(), item.tradeType(), item.price()))
                .histories(histories).failureMessages(update.failureMessages()).createdAt(update.createdAt())
                .confirmedAt(update.confirmedAt()).status(update.resolvedStatus()).build();
    }

    public Update toDomain(final UpdateEntity entity) {
        final UpdateItemEmbeddable item = entity.item();
        final List<ItemHistory> histories = entity.histories().stream()
                .map(history -> ItemHistory.builder().id(history.id()).itemId(history.itemId())
                        .previousUpdateId(history.previousUpdateId()).price(history.price()).revision(history.revision())
                        .collectedAt(history.collectedAt()).validUntil(history.validUntil()).active(history.active()).build())
                .toList();
        return Update.builder().id(entity.id()).replacementId(entity.replacementId()).productId(entity.productId())
                .marketCode(entity.marketCode()).revision(entity.revision()).collectedAt(entity.collectedAt())
                .validUntil(entity.validUntil()).item(new UpdateItem(item.itemId(), item.tradeType(), item.price()))
                .histories(histories).failureMessages(entity.failureMessages()).createdAt(entity.createdAt())
                .confirmedAt(entity.confirmedAt()).status(entity.status()).build();
    }
}
