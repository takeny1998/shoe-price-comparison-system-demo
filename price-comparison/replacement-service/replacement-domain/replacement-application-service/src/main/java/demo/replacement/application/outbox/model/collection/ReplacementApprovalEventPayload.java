package demo.replacement.application.outbox.model.collection;

import lombok.Builder;

import java.util.UUID;

@Builder
public record ReplacementApprovalEventPayload(UUID replacementId, UUID collectionId, long revision) {}
