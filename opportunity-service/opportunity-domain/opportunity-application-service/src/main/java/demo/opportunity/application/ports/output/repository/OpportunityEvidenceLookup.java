package demo.opportunity.application.ports.output.repository;

import java.util.Optional;
import java.util.UUID;

public interface OpportunityEvidenceLookup {
    record Ownership(UUID entryId, boolean pendingTransfer) {}
    record Interpretation(UUID entryId, long revision, String bindingText) {}

    Optional<Ownership> owner(String bindingText);
    Optional<Interpretation> interpretation(UUID observationId);
}
