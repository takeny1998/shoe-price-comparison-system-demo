package demo.shoes.integration.application.port;

import demo.shoes.integration.application.OutboxRecord;
import demo.shoes.integration.domain.PublicationJob;
import demo.shoes.integration.domain.PublicationJob.Key;

import java.time.Instant;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Integration owns requests and responses; the runner translates them to other contexts. */
public final class PublicationOutput {
    private PublicationOutput() {}

    public enum Side { BUY, SELL }
    public record Listing(String market, String listing, String variant, Side side) {}
    public record Scope(String item, String variant) {}
    public record Slot(Scope scope, String market, Side side) {}
    public record Mapping(Scope scope, long revision) {}
    public record Observed(String observationId, Listing listing, long amount,
                           Currency currency, Instant observedAt, long revision) {}
    public record Stage(Slot slot, long amount, Currency currency, String observationId,
                        Instant observedAt, String publicationId) {}
    public record Change(String token, Slot slot) {}
    public record Draft(String token, Scope scope, boolean hasCandidate) {}
    public record Progress(PublicationJob job, Optional<Change> change) {}

    public sealed interface StageRequest {
        Key key();
    }
    public record ContributionRequested(Key key) implements StageRequest {}
    public record ApprovalRequested(Key key) implements StageRequest {}
    public record CompensationRequested(Key key) implements StageRequest {}
    public record ReleaseRequested(Key key) implements StageRequest {}

    public interface StagePublisher {
        void publish(StageRequest request);
    }

    public interface Jobs {
        Optional<Progress> findJob(Key key);
        void saveJob(Progress progress);
    }

    public interface CatalogLookup {
        Optional<Mapping> lookup(Listing listing);
    }

    public interface ObservationLookup {
        Optional<Observed> observation(String observationId);
        Optional<Observed> currentObservation(Listing listing);
        boolean isCurrent(String observationId, long revision);
    }

    public interface MarketState {
        Change stage(Stage command);
        boolean restore(Change change);
        Optional<Draft> prepareRelease(Change change, Predicate<String> stillMappedToScope);
    }

    public interface ReleaseCommit {
        boolean commit(PublicationJob released, Draft draft, Optional<OutboxRecord> message);
    }

    public interface Outbox {
        Optional<OutboxRecord> findMessage(Key key);
        List<OutboxRecord> pending();
        void saveAttempt(OutboxRecord message);
    }

    public interface Delivery {
        Optional<String> deliver(OutboxRecord message);
    }
}
