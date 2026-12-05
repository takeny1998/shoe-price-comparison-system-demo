package demo.opportunity.messaging.inbound;

import demo.opportunity.application.ports.input.ProfitQueryHandler;
import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitView;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ProfitQueryInbound {
    private final ProfitQueryHandler input;

    public ProfitQueryInbound(ProfitQueryHandler input) {
        this.input = input;
    }

    public List<ProfitView> find(UUID entryId) {
        return input.find(Objects.requireNonNull(entryId));
    }
}
