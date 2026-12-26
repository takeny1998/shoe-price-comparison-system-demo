package demo.market.domain;

import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.entity.Item;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Update;
import demo.market.domain.event.UpdateCancelledEvent;
import demo.market.domain.event.UpdateCompletedEvent;
import demo.market.domain.event.UpdateConfirmedEvent;
import demo.market.domain.event.UpdateEvent;
import demo.market.domain.event.UpdateFailedEvent;
import demo.market.domain.exception.MarketDomainException;
import demo.market.domain.valueobject.MarketItemId;
import demo.market.domain.valueobject.UpdateId;
import demo.market.domain.valueobject.UpdateItem;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

@RequiredArgsConstructor
public final class UpdateDomainServiceImpl implements UpdateDomainService {
    private final Clock clock;

    @Override
    public UpdateEvent createUpdate(final Update update, final List<Item> current) {
        final Instant now = clock.instant();
        final List<String> invalid = update.validate();
        if (!invalid.isEmpty()) {
            return UpdateFailedEvent.builder().update(update).failureMessages(invalid).createdAt(now).build();
        }
        final List<String> failures = validateFreshness(update, current);
        update.initialize(now);
        if (!failures.isEmpty()) {
            update.updateFailures(failures);
            update.updateStatus(UpdateStatus.FAILED);
            return UpdateFailedEvent.builder().update(update).updateId(update.updateId())
                    .failureMessages(failures).createdAt(now).build();
        }
        final UpdateItem requested = update.item();
        final List<ItemHistory> histories = new ArrayList<>();
        final List<Item> changed = new ArrayList<>();
        @Nullable Item target = null;
        for (final Item item : current) {
            if (item.itemId().equals(requested.itemId())) {
                target = item;
            } else if (item.active()) {
                histories.add(item.constructHistory());
                item.updateInactive(update.updateId(), update.revision(), update.collectedAt(), update.validUntil());
                changed.add(item);
            }
        }
        if (target == null) {
            target = Item.builder().id(new MarketItemId(UUID.randomUUID())).productId(update.productId())
                    .itemId(requested.itemId()).marketCode(update.marketCode()).tradeType(requested.tradeType())
                    .updateId(update.updateId()).price(requested.price()).revision(update.revision())
                    .collectedAt(update.collectedAt()).validUntil(update.validUntil()).active(true).build();
        } else {
            histories.add(target.constructHistory());
            target.update(update.updateId(), requested.price(), update.revision(), update.collectedAt(), update.validUntil());
        }
        changed.add(target);
        update.updateHistories(histories);
        update.updateStatus(UpdateStatus.COMPLETED);
        return UpdateCompletedEvent.builder().update(update).changedItems(changed).createdAt(now).build();
    }

    @Override
    public UpdateEvent cancelUpdate(final Update update, final List<Item> current,
                                    final Map<UpdateId, UpdateStatus> predecessorStatuses) {
        if (update.status() == UpdateStatus.CANCELLED) {
            return UpdateCancelledEvent.builder().update(update).changedItems(List.of()).createdAt(update.createdAt()).build();
        }
        final List<Item> changed = new ArrayList<>();
        if (update.status() == UpdateStatus.COMPLETED) {
            if (update.confirmedAt() != null) {
                throw new MarketDomainException("확정된 변경은 보상할 수 없습니다.");
            }
            for (final Item item : current) {
                if (!item.updateId().equals(update.updateId())) {
                    continue;
                }
                @Nullable ItemHistory previous = null;
                for (final ItemHistory history : update.histories()) {
                    if (history.itemId().equals(item.itemId())) {
                        previous = history;
                        break;
                    }
                }
                if (previous == null) {
                    if (item.itemId().equals(update.item().itemId())) {
                        item.updateActive(false);
                        changed.add(item);
                    }
                    continue;
                }
                if (previous.active()) {
                    final UpdateStatus status = predecessorStatuses.get(previous.previousUpdateId());
                    if (status != UpdateStatus.COMPLETED) {
                        item.updateActive(false);
                        changed.add(item);
                        continue;
                    }
                }
                item.updateHistory(previous);
                changed.add(item);
            }
        }
        update.updateStatus(UpdateStatus.CANCELLED);
        return UpdateCancelledEvent.builder().update(update).changedItems(changed).createdAt(clock.instant()).build();
    }

    @Override
    public @Nullable UpdateConfirmedEvent confirmUpdate(final Update update) {
        if (update.status() != UpdateStatus.COMPLETED) {
            throw new MarketDomainException("완료된 변경만 확정할 수 있습니다.");
        }
        if (update.confirmedAt() != null) {
            return null;
        }
        final Instant now = clock.instant();
        update.updateConfirmedAt(now);
        return UpdateConfirmedEvent.builder().update(update).createdAt(now).build();
    }

    private List<String> validateFreshness(final Update update, final List<Item> current) {
        for (final Item item : current) {
            if (item.collectedAt().isAfter(update.collectedAt())
                    || (item.collectedAt().equals(update.collectedAt()) && item.revision() > update.revision())) {
                return List.of("현재 시장 상태보다 오래된 변경입니다.");
            }
        }
        return List.of();
    }
}
