package demo.replacement.application.outbox.model.collection;

import java.util.UUID;

public record ReplacementApprovalEventPayload(UUID replacementId, UUID collectionId, long revision) {}
