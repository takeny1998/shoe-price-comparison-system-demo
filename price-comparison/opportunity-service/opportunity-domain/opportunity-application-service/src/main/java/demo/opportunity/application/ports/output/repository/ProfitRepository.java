package demo.opportunity.application.ports.output.repository;

import demo.common.domain.valueobject.ItemId;
import demo.opportunity.domain.entity.Profit;
import java.util.List;

public interface ProfitRepository {
    void saveProfits(List<Profit> profits);

    List<Profit> findAll(ItemId entryId);
}
