package demo.product.application;

import demo.product.domain.Observation;
import demo.product.domain.Observation.Identity;
import demo.product.domain.Observation.Raw;
import demo.product.domain.Observation.Rejection;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

public final class ProductService {
    public interface Store {
        Optional<Observation> find(String eventId);
        Optional<Observation> current(String listing);
        void save(Observation observation, boolean makeCurrent);
    }

    @FunctionalInterface
    public interface QuoteSupply {
        OptionalInt quote(QuoteRequest request);
    }

    public record ApprovalCheck(String listing, String eventId, long revision) {}
    public record QuoteRequest(String candidateId, String memberId, String condition) {}

    private final Store store;
    private final QuoteSupply quotes;

    public ProductService(Store store, QuoteSupply quotes) {
        this.store = store;
        this.quotes = quotes;
    }

    public Observation record(Raw raw) {
        var existing = store.find(raw.eventId());
        if (existing.isPresent()) {
            return existing.get();
        }
        var observation = Observation.initial(raw);
        boolean makeCurrent = store.current(raw.listing()).map(observation::isNewerThan).orElse(true);
        store.save(observation, makeCurrent);
        return observation;
    }

    public Observation reinterpret(String listing, Identity identity) {
        var before = store.current(listing).orElseThrow(
                () -> new IllegalStateException("현재 관측이 없습니다."));
        var after = before.reinterpret(identity);
        if (after != before) {
            store.save(after, true);
        }
        return after;
    }

    public Set<Rejection> approve(ApprovalCheck check) {
        var observed = store.find(check.eventId());
        if (observed.isEmpty()) {
            return Set.of(Rejection.STALE_ID);
        }
        return observed.get().approve(store.current(check.listing()).orElse(null), check.revision());
    }

    public OptionalInt quote(QuoteRequest request) {
        return quotes.quote(request);
    }
}
