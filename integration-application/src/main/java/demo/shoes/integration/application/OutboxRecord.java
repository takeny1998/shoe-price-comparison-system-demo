package demo.shoes.integration.application;

import demo.shoes.integration.domain.PublicationJob.Key;

import java.util.Optional;

public record OutboxRecord(Key publication, Status status, int attempts, Optional<String> lastFailure) {
    public enum Status { PENDING, SENT }

    public static OutboxRecord pending(Key publication) {
        return new OutboxRecord(publication, Status.PENDING, 0, Optional.empty());
    }

    public String id() {
        return "SRS-CANDIDATE-RELEASED-" + publication.id();
    }

    public OutboxRecord afterAttempt(Optional<String> failure) {
        return failure.isPresent()
                ? new OutboxRecord(publication, Status.PENDING, attempts + 1, failure)
                : new OutboxRecord(publication, Status.SENT, attempts + 1, Optional.empty());
    }
}
