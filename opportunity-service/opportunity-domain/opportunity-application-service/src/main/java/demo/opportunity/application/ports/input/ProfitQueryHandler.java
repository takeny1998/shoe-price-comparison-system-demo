package demo.opportunity.application.ports.input;

import demo.opportunity.application.model.ProfitView;

import java.util.List;
import java.util.UUID;

@FunctionalInterface
public interface ProfitQueryHandler {
    List<ProfitView> find(UUID entryId);
}
