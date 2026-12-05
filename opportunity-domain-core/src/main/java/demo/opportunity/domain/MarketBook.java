package demo.opportunity.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class MarketBook {
    public enum Side { BUY, SELL }
    public enum Status { APPLIED, STALE, CANCELLED, RELEASED }

    public record ListingIdentity(String variant, long generation) {}

    public record MarketQuote(String listing, String variant, long generation, String observationId,
                              long revision, Side side, int price, Instant observedAt, Instant validUntil) {
        boolean supersedes(MarketQuote previous) {
            int timeOrder = observedAt.compareTo(previous.observedAt);
            return timeOrder > 0 || (timeOrder == 0 && revision > previous.revision);
        }

        public boolean validAt(Instant at) {
            return !observedAt.isAfter(at) && at.isBefore(validUntil);
        }

        public boolean matchesIdentity(ListingIdentity current) {
            return current != null && generation == current.generation() && variant.equals(current.variant());
        }
    }

    public record Candidate(String id, MarketQuote buy, MarketQuote sell, int spread) {}
    public record Release(String roundId, String variant, Instant at, List<Candidate> candidates) {
        public Release {
            candidates = List.copyOf(candidates);
        }
    }

    public record Publication(MarketBook book, Release release) {}

    private record Entry(MarketQuote quote, String previousRound, Status status) {
        Entry withStatus(Status next) {
            return new Entry(quote, previousRound, next);
        }
    }

    private final Map<String, Entry> rounds;
    private final Map<String, String> currentByListing;

    public MarketBook() {
        this(Map.of(), Map.of());
    }

    private MarketBook(Map<String, Entry> rounds, Map<String, String> currentByListing) {
        this.rounds = Map.copyOf(rounds);
        this.currentByListing = Map.copyOf(currentByListing);
    }

    public Optional<Status> status(String roundId) {
        return Optional.ofNullable(rounds.get(roundId)).map(Entry::status);
    }

    public Optional<MarketQuote> current(String listing) {
        return Optional.ofNullable(currentByListing.get(listing)).map(rounds::get).map(Entry::quote);
    }

    public MarketBook contribute(String roundId, MarketQuote quote) {
        if (rounds.containsKey(roundId)) {
            return this;
        }
        var nextRounds = new LinkedHashMap<>(rounds);
        var previous = currentByListing.get(quote.listing());
        if (previous != null && !quote.supersedes(rounds.get(previous).quote)) {
            nextRounds.put(roundId, new Entry(quote, null, Status.STALE));
            return new MarketBook(nextRounds, currentByListing);
        }
        var nextCurrent = new LinkedHashMap<>(currentByListing);
        nextRounds.put(roundId, new Entry(quote, previous, Status.APPLIED));
        nextCurrent.put(quote.listing(), roundId);
        return new MarketBook(nextRounds, nextCurrent);
    }

    public MarketBook cancel(String roundId) {
        var entry = rounds.get(roundId);
        if (entry == null || entry.status != Status.APPLIED) {
            return this;
        }
        var nextRounds = new LinkedHashMap<>(rounds);
        nextRounds.put(roundId, entry.withStatus(Status.CANCELLED));

        String listing = entry.quote.listing();
        if (!roundId.equals(currentByListing.get(listing))) {
            return new MarketBook(nextRounds, currentByListing);
        }

        var nextCurrent = new LinkedHashMap<>(currentByListing);
        String previous = entry.previousRound;
        while (previous != null && nextRounds.get(previous).status == Status.CANCELLED) {
            previous = nextRounds.get(previous).previousRound;
        }
        if (previous == null) {
            nextCurrent.remove(listing);
        } else {
            nextCurrent.put(listing, previous);
        }
        return new MarketBook(nextRounds, nextCurrent);
    }

    public List<String> releaseListings(String roundId, Instant at) {
        var entry = rounds.get(roundId);
        if (entry == null || entry.status != Status.APPLIED) {
            return List.of();
        }
        return effectiveQuotes(entry.quote.variant(), at).map(MarketQuote::listing).toList();
    }

    public Optional<Publication> release(String roundId, Instant at, Map<String, ListingIdentity> identities) {
        var entry = rounds.get(roundId);
        if (entry == null || entry.status != Status.APPLIED) {
            return Optional.empty();
        }

        String variant = entry.quote.variant();
        var effective = effectiveQuotes(variant, at)
                .filter(quote -> quote.matchesIdentity(identities.get(quote.listing())))
                .sorted(Comparator.comparing(MarketQuote::listing))
                .toList();
        var buys = effective.stream().filter(quote -> quote.side() == Side.BUY).toList();
        var sells = effective.stream().filter(quote -> quote.side() == Side.SELL).toList();
        var candidates = new ArrayList<Candidate>();
        for (var buy : buys) {
            for (var sell : sells) {
                int spread = sell.price() - buy.price();
                if (spread > 0) {
                    candidates.add(new Candidate(roundId + "/" + (candidates.size() + 1), buy, sell, spread));
                }
            }
        }
        var nextRounds = new LinkedHashMap<>(rounds);
        nextRounds.put(roundId, entry.withStatus(Status.RELEASED));
        return Optional.of(new Publication(new MarketBook(nextRounds, currentByListing),
                new Release(roundId, variant, at, candidates)));
    }

    private Stream<MarketQuote> effectiveQuotes(String variant, Instant at) {
        return currentByListing.values().stream()
                .map(roundId -> rounds.get(roundId).quote)
                .filter(quote -> quote.variant().equals(variant) && quote.validAt(at));
    }
}
