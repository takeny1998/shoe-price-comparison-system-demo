package demo.market.domain;

import static org.junit.jupiter.api.Assertions.*;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.entity.Item;
import demo.market.domain.entity.Update;
import demo.market.domain.event.UpdateAlreadyConfirmedEvent;
import demo.market.domain.event.UpdateConfirmedEvent;
import demo.market.domain.event.UpdateFailedEvent;
import demo.market.domain.exception.MarketDomainException;
import demo.market.domain.valueobject.PreviousUpdates;
import demo.market.domain.valueobject.UpdateItem;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

class UpdateDomainServiceImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final ItemId itemId = new ItemId(UUID.randomUUID());
    private final ProductId product = new ProductId(UUID.randomUUID());
    private final UpdateDomainServiceImpl service = new UpdateDomainServiceImpl(clock);

    private Update change(ItemId target, long revision, int price) {
        return change(target, revision, price, now.minusSeconds(10));
    }

    private Update change(ItemId target, long revision, int price, Instant collectedAt) {
        return Update.builder()
                .productId(product)
                .replacementId(new ReplacementId(UUID.randomUUID()))
                .revision(revision)
                .marketCode("구매")
                .period(new PriceValidityPeriod(collectedAt, now.plusSeconds(60)))
                .item(
                        UpdateItem.builder()
                                .itemId(target)
                                .tradeType(TradeType.BUYING)
                                .price(new Money(BigDecimal.valueOf(price)))
                                .build())
                .histories(List.of())
                .failureMessages(List.of())
                .build();
    }

    @Nested
    class CreateUpdate {
        @Test
        void INV_6_과거_요청은_실패로_남고_재초기화는_금지한다() {
            List<Item> current =
                    service.createUpdate(change(itemId, 2, 120), List.of()).changedItems();
            Update stale = change(itemId, 1, 90);
            UpdateFailedEvent rejection =
                    assertInstanceOf(UpdateFailedEvent.class, service.createUpdate(stale, current));
            assertEquals(stale.updateId(), rejection.updateId());
            assertEquals(UpdateStatus.FAILED, stale.resolvedStatus());
            assertEquals(stale.failureMessages(), rejection.failureMessages());
            assertFalse(stale.failureMessages().isEmpty());
            assertTrue(rejection.changedItems().isEmpty());
            assertNull(
                    assertInstanceOf(UpdateFailedEvent.class, service.createUpdate(stale, current))
                            .updateId());
        }

        @Test
        void INV_6_비활성_상태에서도_수집_시각이_차수보다_우선한다() {
            Update first = change(itemId, 1, 100);
            List<Item> items = service.createUpdate(first, List.of()).changedItems();
            service.cancelUpdate(first, items, new PreviousUpdates(Map.of()));

            Update older = change(itemId, 2, 120, first.period().collectedAt().minusSeconds(1));
            UpdateFailedEvent rejection =
                    assertInstanceOf(UpdateFailedEvent.class, service.createUpdate(older, items));

            assertNotNull(rejection.updateId());
            assertEquals(UpdateStatus.FAILED, older.resolvedStatus());
            assertTrue(rejection.changedItems().isEmpty());
            assertFalse(items.getFirst().active());
            assertEquals(first.updateId(), items.getFirst().updateId());
        }

        @Test
        void INV_6_새_수집은_첫_차수부터_시작한다() {
            Update first = change(itemId, 2, 100);
            List<Item> items = service.createUpdate(first, List.of()).changedItems();
            Update newer = change(itemId, 1, 120, first.period().collectedAt().plusSeconds(1));

            List<Item> changed = service.createUpdate(newer, items).changedItems();

            assertEquals(1, changed.size());
            assertEquals(newer.updateId(), changed.getFirst().updateId());
            assertEquals(newer.period().collectedAt(), changed.getFirst().period().collectedAt());
            assertEquals(1, changed.getFirst().revision());
        }

        @Test
        void INV_6_도착_순서와_무관하게_최신_가격을_유지한다() {
            List<Integer> arrivals = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
            Random random = new Random(35);
            for (int round = 0; round < 50; round++) {
                Collections.shuffle(arrivals, random);
                List<Item> items = List.of();
                int latest = 0;

                for (int second : arrivals) {
                    Update update = change(itemId, 1, 100 + second, now.minusSeconds(10 - second));
                    List<Item> changed = service.createUpdate(update, items).changedItems();
                    if (second > latest) {
                        latest = second;
                        items = changed;
                        assertEquals(UpdateStatus.COMPLETED, update.resolvedStatus());
                    } else {
                        assertEquals(UpdateStatus.FAILED, update.resolvedStatus());
                        assertTrue(changed.isEmpty());
                    }

                    assertEquals(1, items.size());
                    assertEquals(
                            new Money(BigDecimal.valueOf(100 + latest)), items.getFirst().price());
                    assertEquals(
                            now.minusSeconds(10 - latest), items.getFirst().period().collectedAt());
                }
            }
        }
    }

    @Nested
    class CancelUpdate {
        @Test
        void INV_7_원래_품목으로_돌아간_정정을_취소하면_양쪽을_복구한다() {
            ItemId otherId = new ItemId(UUID.randomUUID());
            List<Item> first =
                    service.createUpdate(change(itemId, 1, 100), List.of()).changedItems();
            Update second = change(otherId, 2, 120);
            List<Item> prices = service.createUpdate(second, first).changedItems();
            Update third = change(itemId, 3, 140);
            service.createUpdate(third, prices);
            PreviousUpdates previous =
                    new PreviousUpdates(Map.of(second.updateId(), second.resolvedStatus()));
            List<Item> restored = service.cancelUpdate(third, prices, previous).changedItems();
            assertEquals(2, restored.size());
            Item original =
                    restored.stream()
                            .filter(item -> item.itemId().equals(itemId))
                            .findFirst()
                            .orElseThrow();
            Item other =
                    restored.stream()
                            .filter(item -> item.itemId().equals(otherId))
                            .findFirst()
                            .orElseThrow();
            assertFalse(original.active());
            assertEquals(new Money(BigDecimal.valueOf(100)), original.price());
            assertTrue(other.active());
            assertEquals(new Money(BigDecimal.valueOf(120)), other.price());
            assertEquals(second.updateId(), original.updateId());
            assertEquals(second.updateId(), other.updateId());
        }

        @Test
        void INV_7_늦은_보상은_새_가격을_덮거나_취소된_가격을_살리지_않는다() {
            Update first = change(itemId, 1, 100);
            List<Item> items = service.createUpdate(first, List.of()).changedItems();
            Update next = change(itemId, 2, 120);
            service.createUpdate(next, items);
            assertTrue(
                    service.cancelUpdate(first, items, new PreviousUpdates(Map.of()))
                            .changedItems()
                            .isEmpty());
            assertEquals(next.updateId(), items.getFirst().updateId());
            assertEquals(new Money(BigDecimal.valueOf(120)), items.getFirst().price());
            service.cancelUpdate(
                    next,
                    items,
                    new PreviousUpdates(Map.of(first.updateId(), first.resolvedStatus())));
            assertFalse(items.getFirst().active());
        }

        @Test
        void INV_7_최초_가격을_취소하면_비활성화한다() {
            Update first = change(itemId, 1, 100);
            List<Item> items = service.createUpdate(first, List.of()).changedItems();
            assertTrue(first.histories().isEmpty());
            service.cancelUpdate(first, items, new PreviousUpdates(Map.of()));
            assertFalse(items.getFirst().active());
            assertTrue(
                    service.cancelUpdate(first, items, new PreviousUpdates(Map.of()))
                            .changedItems()
                            .isEmpty());
        }

        @Test
        void INV_7_취소_순서와_재수신에_관계없이_마지막_미취소_가격만_남는다() {
            Random random = new Random(35);
            for (int round = 0; round < 50; round++) {
                Update first = change(itemId, 1, 100);
                List<Item> items = service.createUpdate(first, List.of()).changedItems();
                Update last = change(itemId, 2, 120);
                service.createUpdate(last, items);
                boolean cancelledFirst = false;
                boolean cancelledLast = false;
                for (int step = 0; step < 12; step++) {
                    if (random.nextBoolean()) {
                        service.cancelUpdate(first, items, new PreviousUpdates(Map.of()));
                        cancelledFirst = true;
                    } else {
                        service.cancelUpdate(
                                last,
                                items,
                                new PreviousUpdates(
                                        Map.of(first.updateId(), first.resolvedStatus())));
                        cancelledLast = true;
                    }
                    Item current = items.getFirst();
                    assertEquals(!cancelledFirst || !cancelledLast, current.active());
                    if (current.active()) {
                        assertEquals(
                                cancelledLast ? first.updateId() : last.updateId(),
                                current.updateId());
                        assertEquals(
                                new Money(BigDecimal.valueOf(cancelledLast ? 100 : 120)),
                                current.price());
                    }
                }
            }
        }
    }

    @Nested
    class ConfirmUpdate {
        @Test
        void INV_7_복원한_가격을_확정하면_취소로부터_보호한다() {
            Update first = change(itemId, 1, 100);
            List<Item> items = service.createUpdate(first, List.of()).changedItems();
            Update next = change(itemId, 2, 110);
            service.createUpdate(next, items);
            service.cancelUpdate(
                    next,
                    items,
                    new PreviousUpdates(Map.of(first.updateId(), UpdateStatus.COMPLETED)));
            Item item = items.getFirst();
            assertEquals(first.updateId(), item.updateId());
            assertEquals(new Money(BigDecimal.valueOf(100)), item.price());
            assertTrue(item.active());
            assertInstanceOf(UpdateConfirmedEvent.class, service.confirmUpdate(first));
            Instant confirmedAt = first.confirmedAt();
            UpdateDomainServiceImpl later =
                    new UpdateDomainServiceImpl(Clock.fixed(now.plusSeconds(1), ZoneOffset.UTC));
            assertInstanceOf(UpdateAlreadyConfirmedEvent.class, later.confirmUpdate(first));
            assertEquals(confirmedAt, first.confirmedAt());
            assertThrows(
                    MarketDomainException.class,
                    () -> service.cancelUpdate(first, items, new PreviousUpdates(Map.of())));
            assertThrows(MarketDomainException.class, () -> service.confirmUpdate(next));
        }

        @Test
        void INV_7_실패한_변경은_확정하지_않고_반복_취소는_무시한다() {
            Update owner = change(itemId, 2, 120);
            List<Item> items = service.createUpdate(owner, List.of()).changedItems();
            Update failed = change(itemId, 1, 90);
            service.createUpdate(failed, items);
            PreviousUpdates previous = new PreviousUpdates(Map.of());

            assertThrows(MarketDomainException.class, () -> service.confirmUpdate(failed));
            assertEquals(UpdateStatus.FAILED, failed.resolvedStatus());
            assertTrue(service.cancelUpdate(failed, items, previous).changedItems().isEmpty());
            assertEquals(UpdateStatus.CANCELLED, failed.resolvedStatus());
            assertTrue(service.cancelUpdate(failed, items, previous).changedItems().isEmpty());
            assertEquals(owner.updateId(), items.getFirst().updateId());
            assertEquals(new Money(BigDecimal.valueOf(120)), items.getFirst().price());
        }
    }
}
