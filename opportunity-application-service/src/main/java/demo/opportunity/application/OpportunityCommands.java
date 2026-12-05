package demo.opportunity.application;

import demo.opportunity.domain.MarketBook;
import demo.opportunity.domain.MarketBook.ListingIdentity;
import demo.opportunity.domain.MarketBook.MarketQuote;
import demo.opportunity.domain.MarketBook.Publication;
import demo.opportunity.domain.MarketBook.Status;

import java.time.Clock;
import java.util.HashMap;
import java.util.Optional;

public final class OpportunityCommands implements OpportunityInput {
    public interface Store {
        MarketBook load();
        void save(MarketBook book);

        /** 공개 시각, 공개 읽기 모델, 후보별 발행 의무를 함께 반영한다. */
        boolean commit(Publication publication);
    }

    private final Store store;
    private final CatalogIdentityLookup catalog;
    private final Clock clock;

    public OpportunityCommands(Store store, CatalogIdentityLookup catalog, Clock clock) {
        this.store = store;
        this.catalog = catalog;
        this.clock = clock;
    }

    @Override
    public Status contribute(String roundId, MarketQuote quote) {
        var book = store.load();
        var changed = book.contribute(roundId, quote);
        if (book != changed) {
            store.save(changed);
        }
        return changed.status(roundId).orElseThrow();
    }

    @Override
    public Optional<Status> cancel(String roundId) {
        var book = store.load();
        var changed = book.cancel(roundId);
        if (book != changed) {
            store.save(changed);
        }
        return changed.status(roundId);
    }

    @Override
    public ReleaseResult release(String roundId) {
        var book = store.load();
        if (book.status(roundId).orElse(null) == Status.RELEASED) {
            return ReleaseResult.ALREADY_RELEASED;
        }
        var at = clock.instant();
        var identities = new HashMap<String, ListingIdentity>();
        for (var listing : book.releaseListings(roundId, at)) {
            catalog.find(listing).ifPresent(identity -> identities.put(listing, identity));
        }
        return book.release(roundId, at, identities)
                .map(publication -> store.commit(publication) ? ReleaseResult.COMMITTED : ReleaseResult.RETRY)
                .orElse(ReleaseResult.UNAVAILABLE);
    }
}
