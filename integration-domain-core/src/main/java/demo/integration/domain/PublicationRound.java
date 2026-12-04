package demo.integration.domain;

import java.time.Instant;

public record PublicationRound(Input input, Stage stage) {
    public enum Stage { STARTED, CONTRIBUTED, APPROVED, COMPENSATING, CANCELLED, RELEASED }
    public enum Side { BUY, SELL }

    public record Input(String roundId, String listing, String variant, long generation, String observationId,
                        long revision, Side side, int price, Instant observedAt, Instant validUntil) {}

    public static PublicationRound start(Input input) {
        return new PublicationRound(input, Stage.STARTED);
    }

    public PublicationRound contributed(boolean accepted) {
        return move(Stage.STARTED, accepted ? Stage.CONTRIBUTED : Stage.CANCELLED);
    }

    public PublicationRound approved(boolean accepted) {
        return move(Stage.CONTRIBUTED, accepted ? Stage.APPROVED : Stage.COMPENSATING);
    }

    public PublicationRound released() {
        return move(Stage.APPROVED, Stage.RELEASED);
    }

    public PublicationRound compensated() {
        return move(Stage.COMPENSATING, Stage.CANCELLED);
    }

    private PublicationRound move(Stage expected, Stage next) {
        return stage == expected ? new PublicationRound(input, next) : this;
    }
}
