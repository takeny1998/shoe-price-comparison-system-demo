package demo.shoes.runner;

import demo.shoes.integration.application.port.PublicationInput;
import demo.shoes.integration.application.port.PublicationOutput.*;

import java.util.ArrayDeque;
import java.util.List;

/** Deliberately small deterministic fake transport; each runNext advances exactly one BC boundary. */
final class ScenarioQueue implements StagePublisher {
    private final ArrayDeque<StageRequest> pending = new ArrayDeque<>();
    private PublicationInput publication;

    void connect(PublicationInput publication) {
        this.publication = publication;
    }

    @Override
    public void publish(StageRequest request) {
        pending.addLast(request);
    }

    List<String> pendingStages() {
        return pending.stream().map(step -> step.getClass().getSimpleName()).toList();
    }

    String runNext() {
        var next = pending.removeFirst();
        if (next instanceof ContributionRequested req) publication.onContribution(req.key());
        else if (next instanceof ApprovalRequested req) publication.onApproval(req.key());
        else if (next instanceof CompensationRequested req) publication.onCompensation(req.key());
        else if (next instanceof ReleaseRequested req) publication.onRelease(req.key());
        return next.getClass().getSimpleName() + " " + next.key().id();
    }
}
