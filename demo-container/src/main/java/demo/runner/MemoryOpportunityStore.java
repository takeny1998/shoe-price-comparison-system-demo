package demo.runner;

import demo.opportunity.application.OpportunityCommands;
import demo.opportunity.application.OpportunityQuery;
import demo.opportunity.domain.MarketBook;
import demo.opportunity.domain.MarketBook.Candidate;
import demo.opportunity.domain.MarketBook.Publication;
import demo.opportunity.domain.MarketBook.Release;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class MemoryOpportunityStore implements OpportunityCommands.Store, OpportunityQuery.ReleasedCandidates {
    record Notice(String roundId, Candidate candidate, boolean delivered) {}

    private record State(MarketBook book, Map<String, Release> history,
                         Map<String, Release> projection, Map<String, Notice> outbox) {}

    private State state = new State(new MarketBook(), Map.of(), Map.of(), Map.of());
    boolean failNextCommit;

    @Override
    public MarketBook load() {
        return state.book();
    }

    @Override
    public void save(MarketBook book) {
        state = new State(book, state.history(), state.projection(), state.outbox());
    }

    @Override
    public boolean commit(Publication publication) {
        var release = publication.release();
        var history = new LinkedHashMap<>(state.history());
        var projection = new LinkedHashMap<>(state.projection());
        var outbox = new LinkedHashMap<>(state.outbox());
        history.put(release.roundId(), release);
        projection.put(release.variant(), release);
        for (var candidate : release.candidates()) {
            outbox.put(candidate.id(), new Notice(release.roundId(), candidate, false));
        }

        if (failNextCommit) {
            failNextCommit = false;
            return false;
        }
        state = new State(publication.book(), Map.copyOf(history), Map.copyOf(projection), Map.copyOf(outbox));
        return true;
    }

    @Override
    public List<Candidate> findByVariant(String variant) {
        return Optional.ofNullable(state.projection().get(variant)).map(Release::candidates).orElse(List.of());
    }

    void invalidateBinding(String text) {
        var projection = new LinkedHashMap<String, Release>();
        state.projection().forEach((key, release) -> projection.put(key,
                new Release(release.roundId(), release.variant(), release.at(), release.candidates().stream()
                        .filter(candidate -> !candidate.buy().listing().equalsIgnoreCase(text)
                                && !candidate.sell().listing().equalsIgnoreCase(text))
                        .toList())));
        state = new State(state.book(), state.history(), Map.copyOf(projection), state.outbox());
    }

    Optional<Release> release(String roundId) {
        return Optional.ofNullable(state.history().get(roundId));
    }

    List<Notice> notices(String roundId) {
        return state.outbox().values().stream()
                .filter(notice -> notice.roundId().equals(roundId))
                .sorted(java.util.Comparator.comparing(notice -> notice.candidate().id()))
                .toList();
    }

    Optional<Notice> pendingNotice(String candidateId) {
        return Optional.ofNullable(state.outbox().get(candidateId)).filter(notice -> !notice.delivered());
    }

    void markDelivered(Notice notice) {
        var outbox = new LinkedHashMap<>(state.outbox());
        outbox.put(notice.candidate().id(), new Notice(notice.roundId(), notice.candidate(), true));
        state = new State(state.book(), state.history(), state.projection(), Map.copyOf(outbox));
    }
}
