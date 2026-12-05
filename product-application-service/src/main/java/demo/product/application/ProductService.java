package demo.product.application;

import demo.product.domain.Observation;
import demo.product.domain.Observation.Identity;
import demo.product.domain.Observation.Raw;
import demo.product.domain.Observation.Rejection;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

public final class ProductService implements ProductInput {
    public interface Store {
        Optional<Observation> find(String eventId);
        Optional<Observation> current(String listing);
        void save(Observation observation, boolean makeCurrent);
    }

    @FunctionalInterface
    public interface QuoteSupply {
        OptionalInt quote(QuoteRequest request);
    }

    private final Store store;
    private final QuoteSupply quotes;

    public ProductService(Store store, QuoteSupply quotes) {
        this.store = store;
        this.quotes = quotes;
    }

    @Override
    public Observation record(Raw raw) {
        if (raw.eventId().isBlank() || raw.listing().isBlank() || raw.price() <= 0
                || !raw.validUntil().isAfter(raw.observedAt())) {
            throw new IllegalArgumentException("관측 ID, 외부 목록, 양수 가격과 유효한 시간 범위가 필요합니다.");
        }
        Objects.requireNonNull(raw.side());
        var existing = store.find(raw.eventId());
        if (existing.isPresent()) {
            return existing.get();
        }
        var observation = Observation.initial(raw);
        boolean makeCurrent = store.current(raw.listing()).map(observation::isNewerThan).orElse(true);
        store.save(observation, makeCurrent);
        return observation;
    }

    @Override
    public Observation reinterpret(String listing, Identity identity) {
        var before = store.current(listing).orElseThrow(
                () -> new IllegalStateException("현재 관측이 없습니다."));
        var after = before.reinterpret(identity);
        if (after != before) {
            store.save(after, true);
        }
        return after;
    }

    @Override
    public Optional<Identity> contributionIdentity(Observation observation) {
        return observation.contributionIdentity();
    }

    @Override
    public Set<Rejection> approve(ApprovalCheck check) {
        var observed = store.find(check.eventId());
        if (observed.isEmpty()) {
            return Set.of(Rejection.STALE_ID);
        }
        return observed.get().approve(store.current(check.listing()).orElse(null), check.revision());
    }

    @Override
    public OptionalInt quote(QuoteRequest request) {
        return quotes.quote(request);
    }
}
