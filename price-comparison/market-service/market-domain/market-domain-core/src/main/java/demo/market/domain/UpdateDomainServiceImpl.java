package demo.market.domain;

import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.entity.Item;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Update;
import demo.market.domain.event.UpdateAlreadyConfirmedEvent;
import demo.market.domain.event.UpdateCancelledEvent;
import demo.market.domain.event.UpdateCompletedEvent;
import demo.market.domain.event.UpdateConfirmedEvent;
import demo.market.domain.event.UpdateEvent;
import demo.market.domain.event.UpdateFailedEvent;
import demo.market.domain.exception.MarketDomainException;
import demo.market.domain.valueobject.MarketItemId;
import demo.market.domain.valueobject.PreviousUpdates;
import demo.market.domain.valueobject.UpdateItem;

import lombok.RequiredArgsConstructor;

import org.jspecify.annotations.Nullable;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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
            update.fail(failures);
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
                item.supersede(update.updateId(), update.revision(), update.period());
                changed.add(item);
            }
        }

        if (target == null) {
            target = Item.builder().id(new MarketItemId(UUID.randomUUID())).productId(update.productId())
                    .itemId(requested.itemId()).marketCode(update.marketCode()).tradeType(requested.tradeType())
                    .updateId(update.updateId()).price(requested.price()).revision(update.revision())
                    .period(update.period()).active(true).build();
        } else {
            histories.add(target.constructHistory());
            target.replacePrice(
                    update.updateId(),
                    requested.price(),
                    update.revision(),
                    update.period());
        }

        changed.add(target);
        update.complete(histories);
        return UpdateCompletedEvent.builder().update(update).changedItems(changed).createdAt(now).build();
    }

    @Override
    public UpdateCancelledEvent cancelUpdate(final Update update, final List<Item> current,
                                              final PreviousUpdates predecessors) {
        final UpdateStatus status = update.resolvedStatus();
        if (status == UpdateStatus.CANCELLED) {
            return UpdateCancelledEvent.builder()
                    .update(update)
                    .changedItems(List.of())
                    .createdAt(update.createdAt())
                    .build();
        }

        final List<Item> changed;
        if (status == UpdateStatus.COMPLETED) {
            if (update.confirmedAt() != null) {
                throw new MarketDomainException("확정된 변경은 보상할 수 없습니다.");
            }

            changed = compensateOwnedPrices(update, current, predecessors);
        } else {
            changed = List.of();
        }

        update.cancel();
        return UpdateCancelledEvent.builder().update(update).changedItems(changed).createdAt(clock.instant()).build();
    }

    private List<Item> compensateOwnedPrices(final Update update, final List<Item> current,
                                             final PreviousUpdates predecessors) {
        final List<Item> changed = new ArrayList<>();
        for (final Item item : current) {
            if (!item.updateId().equals(update.updateId())) {
                continue;
            }

            final ItemHistory previous = update.histories()
                    .stream()
                    .filter(history -> history.itemId().equals(item.itemId()))
                    .findFirst()
                    .orElse(null);
            if (previous == null) {
                if (!item.itemId().equals(update.item().itemId())) {
                    continue;
                }

                item.deactivate();
            } else if (predecessors.canRestore(previous)) {
                item.restore(previous);
            } else {
                item.deactivate();
            }

            changed.add(item);
        }

        return changed;
    }

    @Override
    public UpdateEvent confirmUpdate(final Update update) {
        if (update.status() != UpdateStatus.COMPLETED) {
            throw new MarketDomainException("완료된 변경만 확정할 수 있습니다.");
        }

        if (update.confirmedAt() != null) {
            return UpdateAlreadyConfirmedEvent.builder().update(update).createdAt(clock.instant()).build();
        }

        final Instant now = clock.instant();
        update.confirm(now);
        return UpdateConfirmedEvent.builder().update(update).createdAt(now).build();
    }

    private List<String> validateFreshness(final Update update, final List<Item> current) {
        for (final Item item : current) {
            if (item.period().collectedAt().isAfter(update.period().collectedAt())
                    || (item.period().collectedAt().equals(update.period().collectedAt())
                            && item.revision() > update.revision())) {
                return List.of("현재 시장 상태보다 오래된 변경입니다.");
            }
        }

        return List.of();
    }
}
