package demo.opportunity.application.ports.output.repository;

import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitView;

import java.util.List;
import java.util.UUID;

@FunctionalInterface
public interface ReleasedProfitReadPort {
    List<ProfitView> byEntry(UUID entryId);
}
