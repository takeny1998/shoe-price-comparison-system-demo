package demo.shoes.integration.domain;

import java.util.Optional;

public final class PublicationJob {
    private final Key key;
    private final Status status;

    private PublicationJob(Key key, Status status) {
        this.key = key;
        this.status = status;
    }

    public Key key() {
        return key;
    }

    public Status status() {
        return status;
    }

    public record Key(String observationId, long mappingRevision, long observationRevision) {
        public Key(String observationId, long mappingRevision) {
            this(observationId, mappingRevision, 1);
        }
        public String id() {
            return observationId + "@" + mappingRevision + "@" + observationRevision;
        }
    }

    public enum Status { PENDING, CONTRIBUTED, APPROVED, RELEASED, COMPENSATING, CANCELLED }

    public static PublicationJob start(Key key) {
        return new PublicationJob(key, Status.PENDING);
    }

    public PublicationJob abandon() {
        return transition(Status.PENDING, Status.CANCELLED);
    }

    public PublicationJob contribute() {
        return transition(Status.PENDING, Status.CONTRIBUTED);
    }

    public Optional<PublicationJob> approveAgainst(Key currentAuthority) {
        if (!key.equals(currentAuthority)) {
            return Optional.empty();
        }
        return Optional.of(transition(Status.CONTRIBUTED, Status.APPROVED));
    }

    public PublicationJob beginCompensation() {
        if (status != Status.CONTRIBUTED && status != Status.APPROVED) {
            throw new IllegalStateException("보상할 수 없는 회차 상태: " + status);
        }
        return new PublicationJob(key, Status.COMPENSATING);
    }

    public PublicationJob cancel() {
        return transition(Status.COMPENSATING, Status.CANCELLED);
    }

    public PublicationJob release() {
        return transition(Status.APPROVED, Status.RELEASED);
    }

    private PublicationJob transition(Status expected, Status next) {
        if (status != expected) {
            throw new IllegalStateException(status + " 상태에서는 " + next + " 상태로 이동할 수 없습니다.");
        }
        return new PublicationJob(key, next);
    }
}
