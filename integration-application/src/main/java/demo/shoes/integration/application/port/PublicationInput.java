package demo.shoes.integration.application.port;

import demo.shoes.integration.application.OutboxRecord;
import demo.shoes.integration.domain.PublicationJob.Key;
import demo.shoes.integration.domain.PublicationJob.Status;

import java.util.List;
import java.util.Optional;

public interface PublicationInput {
    record Round(Key key, Status status) {}
    enum ApprovalResult { APPROVED, CANCELLED_RESTORED, CANCELLED_SUPERSEDED, ALREADY_HANDLED }
    enum ReleaseResult { RELEASED, CANCELLED_SUPERSEDED, COMMIT_FAILED, ALREADY_HANDLED }

    Optional<Round> start(String observationId);
    void onContribution(Key key);
    void onApproval(Key key);
    void onCompensation(Key key);
    void onRelease(Key key);

    Optional<Round> contribute(String observationId);
    ApprovalResult approve(Key key);
    ReleaseResult release(Key key);
    Optional<Round> findRound(Key key);
    Optional<OutboxRecord> findOutbox(Key key);
    List<OutboxRecord> dispatchPending();
}
