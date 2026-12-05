package demo.opportunity.domain;

import demo.opportunity.domain.MarketBook.ListingIdentity;
import demo.opportunity.domain.MarketBook.MarketQuote;
import demo.opportunity.domain.MarketBook.Side;
import demo.opportunity.domain.MarketBook.Status;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MarketBookTest {
    private static final Instant NOW = Instant.EPOCH.plusSeconds(10);
    private static final ListingIdentity FIRST_BINDING = new ListingIdentity("별빛/270", 1);

    @Test
    void onlyCurrentOwnerRestoresAndSkipsCancelledPredecessors() {
        var book = new MarketBook().contribute("원래", quote("구매", Side.BUY, 90, 0, 20))
                .contribute("A", quote("구매", Side.BUY, 95, 1, 20))
                .contribute("B", quote("구매", Side.BUY, 100, 3, 20))
                .contribute("지연", quote("구매", Side.BUY, 75, 2, 20));
        assertEquals(Status.STALE, book.status("지연").orElseThrow());

        var afterA = book.cancel("A");
        assertEquals(100, afterA.current("구매").orElseThrow().price());
        var afterB = afterA.cancel("B");
        assertEquals(90, afterB.current("구매").orElseThrow().price());
        assertSame(afterB, afterB.cancel("B"));
    }

    @Test
    void releaseEvaluatesAllEffectivePairsAndPreventsCompensation() {
        var book = new MarketBook()
                .contribute("B1", quote("구매1", Side.BUY, 100, 0, 20))
                .contribute("B2", quote("구매2", Side.BUY, 101, 1, 20))
                .contribute("S0", quote("만료", Side.SELL, 1000, 2, 10))
                .contribute("S1", quote("판매1", Side.SELL, 110, 3, 20))
                .contribute("S2", quote("판매2", Side.SELL, 120, 4, 20))
                .contribute("S3", quote("이전 연결", Side.SELL, 130, 4, 20));
        var identities = Map.of("구매1", FIRST_BINDING, "구매2", FIRST_BINDING,
                "판매1", FIRST_BINDING, "판매2", FIRST_BINDING, "만료", FIRST_BINDING,
                "이전 연결", new ListingIdentity("별빛/270", 2));
        assertEquals(5, book.releaseListings("B1", NOW).size());
        assertFalse(book.releaseListings("B1", NOW).contains("만료"));
        var publication = book.release("B1", NOW, identities).orElseThrow();
        assertEquals(List.of(10, 20, 9, 19),
                publication.release().candidates().stream().map(MarketBook.Candidate::spread).toList());
        assertEquals(Status.RELEASED, publication.book().status("B1").orElseThrow());
        assertSame(publication.book(), publication.book().cancel("B1"));
        assertTrue(publication.book().release("B1", NOW, identities).isEmpty());
    }

    @Test
    void noEligiblePairStillAllowsAnEmptyRelease() {
        var buyers = new MarketBook().contribute("B1", quote("구매1", Side.BUY, 100, 0, 20))
                .contribute("B2", quote("구매2", Side.BUY, 120, 0, 20));
        var identities = Map.of("구매1", FIRST_BINDING, "구매2", FIRST_BINDING, "판매", FIRST_BINDING);
        assertTrue(buyers.release("B2", NOW, identities).orElseThrow().release().candidates().isEmpty());
        var withUnprofitableSell = buyers.contribute("S", quote("판매", Side.SELL, 100, 0, 20));
        assertTrue(withUnprofitableSell.release("S", NOW, identities).orElseThrow()
                .release().candidates().isEmpty());
    }

    private MarketQuote quote(String listing, Side side, int price, long observed, long valid) {
        return new MarketQuote(listing, "별빛/270", 1, listing + observed, 1, side, price,
                Instant.EPOCH.plusSeconds(observed), Instant.EPOCH.plusSeconds(valid));
    }
}
