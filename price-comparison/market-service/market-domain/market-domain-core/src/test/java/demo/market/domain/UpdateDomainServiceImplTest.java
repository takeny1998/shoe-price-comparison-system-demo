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

    private Update change(long revision, int price) {
        return Update.builder().productId(product).replacementId(new ReplacementId(UUID.randomUUID()))
                .revision(revision).marketCode("구매").collectedAt(now.minusSeconds(10)).validUntil(now.plusSeconds(60))
                .item(new UpdateItem(itemId, TradeType.BUYING, new Money(BigDecimal.valueOf(price))))
                .histories(List.of()).failureMessages(List.of()).build();
    }

    @Test
    void staleChangeHasAnIdentityButInvalidCreationDoesNotCreateAnotherRound() {
        var current = service.createUpdate(change(2, 120), List.of()).changedItems();
        var stale = change(1, 90);
        var rejection = assertInstanceOf(UpdateFailedEvent.class, service.createUpdate(stale, current));
        assertEquals(stale.updateId(), rejection.updateId());
        assertEquals(UpdateStatus.FAILED, stale.resolvedStatus());
        assertEquals(stale.failureMessages(), rejection.failureMessages());
        assertFalse(stale.failureMessages().isEmpty());
        assertTrue(rejection.changedItems().isEmpty());
        assertNull(assertInstanceOf(UpdateFailedEvent.class, service.createUpdate(stale, current)).updateId());
    }

    @Test
    void lateCompensationCannotOverwriteNewOwnerOrReviveCancelledPrice() {
        var first = change(1, 100);
        var items = service.createUpdate(first, List.of()).changedItems();
        var next = change(2, 120);
        service.createUpdate(next, items);
        assertTrue(service.cancelUpdate(first, items, Map.of()).changedItems().isEmpty());
        assertEquals(next.updateId(), items.getFirst().updateId());
        assertEquals(new Money(BigDecimal.valueOf(120)), items.getFirst().price());
        service.cancelUpdate(next, items, Map.of(first.updateId(), first.resolvedStatus()));
        assertFalse(items.getFirst().active());
    }

    @Test
    void restoresEligiblePredecessorAndProtectsConfirmedPrice() {
        var first = change(1, 100);
        var items = service.createUpdate(first, List.of()).changedItems();
        var next = change(2, 110);
        service.createUpdate(next, items);
        service.cancelUpdate(next, items, Map.of(first.updateId(), UpdateStatus.COMPLETED));
        var item = items.getFirst();
        assertEquals(first.updateId(), item.updateId());
        assertEquals(new Money(BigDecimal.valueOf(100)), item.price());
        assertTrue(item.active());
        assertInstanceOf(UpdateConfirmedEvent.class, service.confirmUpdate(first));
        var confirmedAt = first.confirmedAt();
        var later = new UpdateDomainServiceImpl(Clock.fixed(now.plusSeconds(1), ZoneOffset.UTC));
        assertInstanceOf(UpdateAlreadyConfirmedEvent.class, later.confirmUpdate(first));
        assertEquals(confirmedAt, first.confirmedAt());
        assertThrows(MarketDomainException.class, () -> service.cancelUpdate(first, items, Map.of()));
        assertThrows(MarketDomainException.class, () -> service.confirmUpdate(next));
    }

    @Test
    void removesFirstPriceWithoutInventingHistory() {
        var first = change(1, 100);
        var items = service.createUpdate(first, List.of()).changedItems();
        assertTrue(first.histories().isEmpty());
        service.cancelUpdate(first, items, Map.of());
        assertFalse(items.getFirst().active());
        assertTrue(service.cancelUpdate(first, items, Map.of()).changedItems().isEmpty());
    }
}
