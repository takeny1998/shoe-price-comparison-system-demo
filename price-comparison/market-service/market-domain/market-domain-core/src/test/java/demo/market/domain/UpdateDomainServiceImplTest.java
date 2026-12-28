package demo.market.domain;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.entity.Update;
import demo.market.domain.event.UpdateAlreadyConfirmedEvent;
import demo.market.domain.event.UpdateConfirmedEvent;
import demo.market.domain.event.UpdateFailedEvent;
import demo.market.domain.exception.MarketDomainException;
import demo.market.domain.valueobject.PreviousUpdates;
import demo.market.domain.valueobject.UpdateItem;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UpdateDomainServiceImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final ItemId itemId = new ItemId(UUID.randomUUID());
    private final ProductId product = new ProductId(UUID.randomUUID());
    private final UpdateDomainServiceImpl service = new UpdateDomainServiceImpl(clock);

    private Update change(ItemId target, long revision, int price) {
        return change(target, revision, price, now.minusSeconds(10));
    }

    @Test
    void staleChangeHasAnIdentityButInvalidCreationDoesNotCreateAnotherRound() {
        var current = service.createUpdate(change(itemId, 2, 120), List.of()).changedItems();
        var stale = change(itemId, 1, 90);
        var rejection = assertInstanceOf(UpdateFailedEvent.class, service.createUpdate(stale, current));
        assertEquals(stale.updateId(), rejection.updateId());
        assertEquals(UpdateStatus.FAILED, stale.resolvedStatus());
        assertEquals(stale.failureMessages(), rejection.failureMessages());
        assertFalse(stale.failureMessages().isEmpty());
        assertTrue(rejection.changedItems().isEmpty());
        assertNull(assertInstanceOf(UpdateFailedEvent.class, service.createUpdate(stale, current)).updateId());
    }

    @Test
    void restoresBothSidesWhenReidentificationReturnsToTheFirstItem() {
        var otherId = new ItemId(UUID.randomUUID());
        var first = service.createUpdate(change(itemId, 1, 100), List.of()).changedItems();
        var second = change(otherId, 2, 120);
        var prices = service.createUpdate(second, first).changedItems();
        var third = change(itemId, 3, 140);
        service.createUpdate(third, prices);
        var previous = new PreviousUpdates(Map.of(second.updateId(), second.resolvedStatus()));
        var restored = service.cancelUpdate(third, prices, previous).changedItems();
        assertEquals(2, restored.size());
        var original = restored.stream().filter(item -> item.itemId().equals(itemId)).findFirst().orElseThrow();
        var other = restored.stream().filter(item -> item.itemId().equals(otherId)).findFirst().orElseThrow();
        assertFalse(original.active());
        assertEquals(new Money(BigDecimal.valueOf(100)), original.price());
        assertTrue(other.active());
        assertEquals(new Money(BigDecimal.valueOf(120)), other.price());
        assertEquals(second.updateId(), original.updateId());
        assertEquals(second.updateId(), other.updateId());
    }

    @Test
    void lateCompensationCannotOverwriteNewOwnerOrReviveCancelledPrice() {
        var first = change(itemId, 1, 100);
        var items = service.createUpdate(first, List.of()).changedItems();
        var next = change(itemId, 2, 120);
        service.createUpdate(next, items);
        assertTrue(service.cancelUpdate(first, items, new PreviousUpdates(Map.of())).changedItems().isEmpty());
        assertEquals(next.updateId(), items.getFirst().updateId());
        assertEquals(new Money(BigDecimal.valueOf(120)), items.getFirst().price());
        service.cancelUpdate(next, items, new PreviousUpdates(Map.of(first.updateId(), first.resolvedStatus())));
        assertFalse(items.getFirst().active());
    }

    @Test
    void restoresEligiblePredecessorAndProtectsConfirmedPrice() {
        var first = change(itemId, 1, 100);
        var items = service.createUpdate(first, List.of()).changedItems();
        var next = change(itemId, 2, 110);
        service.createUpdate(next, items);
        service.cancelUpdate(next, items, new PreviousUpdates(Map.of(first.updateId(), UpdateStatus.COMPLETED)));
        var item = items.getFirst();
        assertEquals(first.updateId(), item.updateId());
        assertEquals(new Money(BigDecimal.valueOf(100)), item.price());
        assertTrue(item.active());
        assertInstanceOf(UpdateConfirmedEvent.class, service.confirmUpdate(first));
        var confirmedAt = first.confirmedAt();
        var later = new UpdateDomainServiceImpl(Clock.fixed(now.plusSeconds(1), ZoneOffset.UTC));
        assertInstanceOf(UpdateAlreadyConfirmedEvent.class, later.confirmUpdate(first));
        assertEquals(confirmedAt, first.confirmedAt());
        assertThrows(MarketDomainException.class, () -> service.cancelUpdate(first, items, new PreviousUpdates(Map.of())));
        assertThrows(MarketDomainException.class, () -> service.confirmUpdate(next));
    }

    @Test
    void removesFirstPriceWithoutInventingHistory() {
        var first = change(itemId, 1, 100);
        var items = service.createUpdate(first, List.of()).changedItems();
        assertTrue(first.histories().isEmpty());
        service.cancelUpdate(first, items, new PreviousUpdates(Map.of()));
        assertFalse(items.getFirst().active());
        assertTrue(service.cancelUpdate(first, items, new PreviousUpdates(Map.of())).changedItems().isEmpty());
    }

    @Test
    void cancelledPriceStillRejectsAnOlderCollectionEvenWithAHigherRevision() {
        var first = change(itemId, 1, 100);
        var items = service.createUpdate(first, List.of()).changedItems();
        service.cancelUpdate(first, items, new PreviousUpdates(Map.of()));

        var older = change(itemId, 2, 120, first.collectedAt().minusSeconds(1));
        var rejection = assertInstanceOf(UpdateFailedEvent.class, service.createUpdate(older, items));

        assertNotNull(rejection.updateId());
        assertEquals(UpdateStatus.FAILED, older.resolvedStatus());
        assertTrue(rejection.changedItems().isEmpty());
        assertFalse(items.getFirst().active());
        assertEquals(first.updateId(), items.getFirst().updateId());
    }

    @Test
    void newerCollectionCanStartAtRevisionOne() {
        var first = change(itemId, 2, 100);
        var items = service.createUpdate(first, List.of()).changedItems();
        var newer = change(itemId, 1, 120, first.collectedAt().plusSeconds(1));

        var changed = service.createUpdate(newer, items).changedItems();

        assertEquals(1, changed.size());
        assertEquals(newer.updateId(), changed.getFirst().updateId());
        assertEquals(newer.collectedAt(), changed.getFirst().collectedAt());
        assertEquals(1, changed.getFirst().revision());
    }

    private Update change(ItemId target, long revision, int price, Instant collectedAt) {
        return Update.builder().productId(product).replacementId(new ReplacementId(UUID.randomUUID()))
                .revision(revision).marketCode("구매").collectedAt(collectedAt).validUntil(now.plusSeconds(60))
                .item(new UpdateItem(target, TradeType.BUYING, new Money(BigDecimal.valueOf(price))))
                .histories(List.of()).failureMessages(List.of()).build();
    }
}
