package demo.integration.application;

import demo.integration.domain.PublicationRound;
import demo.integration.domain.PublicationRound.Input;

import java.util.Optional;
import java.util.function.UnaryOperator;

public final class PublicationService implements PublicationInput {
    public sealed interface Request permits Contribute, CheckApproval, Release, Compensate {}

    public record Contribute(Input input) implements Request {}
    public record CheckApproval(String roundId, String listing, String observationId, long revision) implements Request {}
    public record Release(String roundId) implements Request {}
    public record Compensate(String roundId) implements Request {}

    public interface Store {
        Optional<PublicationRound> find(String roundId);
        void commit(PublicationRound round, Optional<Request> request);
    }

    private final Store store;

    public PublicationService(Store store) {
        this.store = store;
    }

    @Override
    public void start(Input input) {
        if (store.find(input.roundId()).isEmpty()) {
            commit(PublicationRound.start(input));
        }
    }

    @Override
    public void onContribution(String roundId, boolean accepted) {
        advance(roundId, round -> round.contributed(accepted));
    }

    @Override
    public void onApproval(String roundId, boolean accepted) {
        advance(roundId, round -> round.approved(accepted));
    }

    @Override
    public void onRelease(String roundId) {
        advance(roundId, PublicationRound::released);
    }

    @Override
    public void onCompensation(String roundId) {
        advance(roundId, PublicationRound::compensated);
    }

    private void advance(String roundId, UnaryOperator<PublicationRound> transition) {
        store.find(roundId).ifPresent(round -> {
            var next = transition.apply(round);
            if (next != round) {
                commit(next);
            }
        });
    }

    private void commit(PublicationRound round) {
        var input = round.input();
        Request next = switch (round.stage()) {
            case STARTED -> new Contribute(input);
            case CONTRIBUTED -> new CheckApproval(input.roundId(), input.listing(),
                    input.observationId(), input.revision());
            case APPROVED -> new Release(input.roundId());
            case COMPENSATING -> new Compensate(input.roundId());
            case CANCELLED, RELEASED -> null;
        };
        store.commit(round, Optional.ofNullable(next));
    }
}
