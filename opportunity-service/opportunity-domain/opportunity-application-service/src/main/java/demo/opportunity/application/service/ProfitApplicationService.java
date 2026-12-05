package demo.opportunity.application.service;

import demo.opportunity.application.model.ProfitView;
import demo.opportunity.application.model.ProfitView.Side;
import demo.opportunity.application.ports.input.ProfitQueryHandler;
import demo.opportunity.application.ports.output.repository.OpportunityEvidenceLookup;
import demo.opportunity.application.ports.output.repository.ReleasedProfitReadPort;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class ProfitApplicationService implements ProfitQueryHandler {
    private final ReleasedProfitReadPort released;
    private final OpportunityEvidenceLookup evidence;
    private final Clock clock;

    public ProfitApplicationService(ReleasedProfitReadPort released, OpportunityEvidenceLookup evidence, Clock clock) {
        this.released = released;
        this.evidence = evidence;
        this.clock = clock;
    }

    @Override
    public List<ProfitView> find(UUID entryId) {
        var now = clock.instant();
        return released.byEntry(entryId).stream()
                .filter(row -> now.isBefore(row.buy().validUntil()) && now.isBefore(row.sell().validUntil()))
                .filter(row -> current(entryId, row.buy()) && current(entryId, row.sell()))
                .toList();
    }

    private boolean current(UUID entryId, Side side) {
        return evidence.owner(side.bindingText()).filter(owner -> !owner.pendingTransfer() && entryId.equals(owner.entryId()))
                .flatMap(owner -> evidence.interpretation(side.observationId()))
                .filter(observed -> entryId.equals(observed.entryId()) && side.revision() == observed.revision()
                        && side.bindingText().equals(observed.bindingText()))
                .isPresent();
    }
}
