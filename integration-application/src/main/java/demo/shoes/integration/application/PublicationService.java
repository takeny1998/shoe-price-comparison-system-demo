package demo.shoes.integration.application;

import demo.shoes.integration.application.port.PublicationInput;
import demo.shoes.integration.application.port.PublicationOutput.*;
import demo.shoes.integration.application.port.PublicationOutput.CatalogLookup;
import demo.shoes.integration.application.port.PublicationOutput.Delivery;
import demo.shoes.integration.application.port.PublicationOutput.Jobs;
import demo.shoes.integration.application.port.PublicationOutput.MarketState;
import demo.shoes.integration.application.port.PublicationOutput.ObservationLookup;
import demo.shoes.integration.application.port.PublicationOutput.Outbox;
import demo.shoes.integration.application.port.PublicationOutput.Progress;
import demo.shoes.integration.application.port.PublicationOutput.ReleaseCommit;
import demo.shoes.integration.domain.PublicationJob;
import demo.shoes.integration.domain.PublicationJob.Key;
import demo.shoes.integration.domain.PublicationJob.Status;

import java.util.List;
import java.util.Optional;

public final class PublicationService implements PublicationInput {
    private final Jobs jobs;
    private final CatalogLookup catalog;
    private final ObservationLookup observations;
    private final MarketState market;
    private final ReleaseCommit release;
    private final Outbox outbox;
    private final Delivery delivery;
    private final StagePublisher stages;

    public PublicationService(Jobs jobs, CatalogLookup catalog, ObservationLookup observations, MarketState market,
                              ReleaseCommit release, Outbox outbox, Delivery delivery) {
        this.jobs = jobs;
        this.catalog = catalog;
        this.observations = observations;
        this.market = market;
        this.release = release;
        this.outbox = outbox;
        this.delivery = delivery;
        this.stages = request -> {};
    }

    public PublicationService(Jobs jobs, CatalogLookup catalog, ObservationLookup observations, MarketState market,
                              ReleaseCommit release, Outbox outbox, Delivery delivery, StagePublisher stages) {
        this.jobs = jobs;
        this.catalog = catalog;
        this.observations = observations;
        this.market = market;
        this.release = release;
        this.outbox = outbox;
        this.delivery = delivery;
        this.stages = stages;
    }

    /** Queued protocol: stage request publication does not perform the next BC operation. */
    @Override
    public Optional<Round> start(String observationId) {
        var source = observations.observation(observationId);
        if (source.isEmpty()) return Optional.empty();
        var mapping = catalog.lookup(source.get().listing());
        if (mapping.isEmpty()) return Optional.empty();
        var key = new Key(observationId, mapping.get().revision(), source.get().revision());
        var existing = jobs.findJob(key);
        if (existing.isPresent()) return Optional.of(new Round(key, existing.get().job().status()));
        if (!observations.isCurrent(observationId, source.get().revision())) return Optional.empty();
        var pending = PublicationJob.start(key);
        jobs.saveJob(new Progress(pending, Optional.empty()));
        stages.publish(new ContributionRequested(key));
        return Optional.of(new Round(key, Status.PENDING));
    }

    @Override
    public void onContribution(Key key) {
        var progress = jobs.findJob(key).orElseThrow();
        if (progress.job().status() != Status.PENDING) return;
        var source = observations.observation(key.observationId()).orElseThrow();
        var mapping = catalog.lookup(source.listing());
        if (!observations.isCurrent(key.observationId(), key.observationRevision())
                || mapping.isEmpty() || mapping.get().revision() != key.mappingRevision()) {
            jobs.saveJob(new Progress(progress.job().abandon(), Optional.empty()));
            return;
        }
        var slot = new Slot(mapping.get().scope(), source.listing().market(),
                source.listing().side());
        var change = market.stage(new Stage(slot, source.amount(), source.currency(),
                source.observationId(), source.observedAt(), key.id()));
        jobs.saveJob(new Progress(progress.job().contribute(), Optional.of(change)));
        stages.publish(new ApprovalRequested(key));
    }

    @Override
    public void onApproval(Key key) {
        var progress = jobs.findJob(key).orElseThrow();
        if (progress.job().status() != Status.CONTRIBUTED) return;
        var source = observations.observation(key.observationId()).orElseThrow();
        var current = observations.currentObservation(source.listing());
        var mapping = catalog.lookup(source.listing());
        boolean authorized = observations.isCurrent(key.observationId(), key.observationRevision())
                && current.filter(c -> c.observationId().equals(key.observationId())
                        && c.revision() == key.observationRevision()).isPresent()
                && mapping.filter(m -> m.revision() == key.mappingRevision()).isPresent();
        if (authorized) {
            jobs.saveJob(new Progress(progress.job().approveAgainst(key).orElseThrow(), progress.change()));
            stages.publish(new ReleaseRequested(key));
        } else {
            jobs.saveJob(new Progress(progress.job().beginCompensation(), progress.change()));
            stages.publish(new CompensationRequested(key));
        }
    }

    @Override
    public void onCompensation(Key key) {
        var progress = jobs.findJob(key).orElseThrow();
        if (progress.job().status() != Status.COMPENSATING) return;
        progress.change().ifPresent(market::restore);
        jobs.saveJob(new Progress(progress.job().cancel(), Optional.empty()));
    }

    @Override
    public void onRelease(Key key) {
        var progress = jobs.findJob(key).orElseThrow();
        if (progress.job().status() != Status.APPROVED) return;
        if (!observations.isCurrent(key.observationId(), key.observationRevision())) {
            jobs.saveJob(new Progress(progress.job().beginCompensation(), progress.change()));
            stages.publish(new CompensationRequested(key));
            return;
        }
        release(key);
    }

    @Override
    public Optional<Round> contribute(String observationId) {
        var recorded = observations.observation(observationId);
        if (recorded.isEmpty()) {
            return Optional.empty();
        }
        var source = recorded.get();
        var mapping = catalog.lookup(source.listing());
        if (mapping.isEmpty()) {
            return Optional.empty();
        }
        var binding = mapping.get();
        var key = new Key(observationId, binding.revision(), source.revision());
        var existing = jobs.findJob(key);
        if (existing.isPresent()) {
            return Optional.of(new Round(key, existing.get().job().status()));
        }
        var current = observations.currentObservation(source.listing());
        if (current.filter(observation -> observation.observationId().equals(observationId)).isEmpty()) {
            return Optional.empty();
        }

        var pending = PublicationJob.start(key);
        jobs.saveJob(new Progress(pending, Optional.empty()));
        var target = binding.scope();
        var side = switch (source.listing().side()) {
            case BUY -> Side.BUY;
            case SELL -> Side.SELL;
        };
        var slot = new Slot(new Scope(target.item(), target.variant()), source.listing().market(), side);
        var change = market.stage(new Stage(slot, source.amount(), source.currency(), observationId,
                source.observedAt(), key.id()));
        var contributed = pending.contribute();
        jobs.saveJob(new Progress(contributed, Optional.of(change)));
        return Optional.of(new Round(key, contributed.status()));
    }

    @Override
    public ApprovalResult approve(Key key) {
        var progress = jobs.findJob(key).orElseThrow(() -> new IllegalArgumentException("등록되지 않은 공개 회차입니다."));
        var job = progress.job();
        if (job.status() != Status.CONTRIBUTED) {
            return ApprovalResult.ALREADY_HANDLED;
        }

        var change = progress.change().orElseThrow();
        var current = observations.observation(key.observationId())
                .flatMap(recorded -> observations.currentObservation(recorded.listing()));
        var authority = current.flatMap(recorded -> catalog.lookup(recorded.listing())
                .map(mapping -> new Key(recorded.observationId(), mapping.revision(), recorded.revision())));
        var approved = observations.isCurrent(key.observationId(), key.observationRevision())
                ? authority.flatMap(job::approveAgainst) : Optional.<PublicationJob>empty();
        if (approved.isPresent()) {
            jobs.saveJob(new Progress(approved.get(), Optional.of(change)));
            return ApprovalResult.APPROVED;
        }

        var compensating = job.beginCompensation();
        jobs.saveJob(new Progress(compensating, Optional.of(change)));
        var restored = market.restore(change);
        jobs.saveJob(new Progress(compensating.cancel(), Optional.empty()));
        return restored ? ApprovalResult.CANCELLED_RESTORED : ApprovalResult.CANCELLED_SUPERSEDED;
    }

    @Override
    public ReleaseResult release(Key key) {
        var progress = jobs.findJob(key).orElseThrow(() -> new IllegalArgumentException("등록되지 않은 공개 회차입니다."));
        var job = progress.job();
        if (job.status() != Status.APPROVED) {
            return ReleaseResult.ALREADY_HANDLED;
        }
        var change = progress.change().orElseThrow();
        var draft = market.prepareRelease(change,
                observationId -> isMappedToScope(observationId, change.slot().scope()));
        if (draft.isEmpty()) {
            var compensating = job.beginCompensation();
            jobs.saveJob(new Progress(compensating, Optional.of(change)));
            market.restore(change);
            jobs.saveJob(new Progress(compensating.cancel(), Optional.empty()));
            return ReleaseResult.CANCELLED_SUPERSEDED;
        }
        var message = draft.get().hasCandidate()
                ? Optional.of(OutboxRecord.pending(key)) : Optional.<OutboxRecord>empty();
        return release.commit(job.release(), draft.get(), message)
                ? ReleaseResult.RELEASED : ReleaseResult.COMMIT_FAILED;
    }

    private boolean isMappedToScope(String observationId, Scope scope) {
        return observations.observation(observationId)
                .flatMap(recorded -> catalog.lookup(recorded.listing()))
                .filter(mapping -> scope.item().equals(mapping.scope().item())
                        && scope.variant().equals(mapping.scope().variant()))
                .isPresent();
    }

    @Override
    public Optional<Round> findRound(Key key) {
        return jobs.findJob(key).map(progress -> new Round(key, progress.job().status()));
    }

    @Override
    public Optional<OutboxRecord> findOutbox(Key key) {
        return outbox.findMessage(key);
    }

    @Override
    public List<OutboxRecord> dispatchPending() {
        return outbox.pending().stream().map(message -> {
            var attempted = message.afterAttempt(delivery.deliver(message));
            outbox.saveAttempt(attempted);
            return attempted;
        }).toList();
    }
}
