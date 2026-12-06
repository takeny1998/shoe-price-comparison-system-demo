package demo.opportunity.application.ports.output;

import demo.common.domain.CatalogEntryId;
import demo.opportunity.domain.entity.Profit;
import java.util.List;

public interface ProfitRepository {
    void saveProfits(List<Profit> profits);

    List<Profit> findAll(CatalogEntryId entryId);
}
