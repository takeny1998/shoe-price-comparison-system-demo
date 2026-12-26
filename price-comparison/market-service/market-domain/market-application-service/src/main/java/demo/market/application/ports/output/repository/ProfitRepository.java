package demo.market.application.ports.output.repository;

import demo.common.domain.valueobject.ItemId;
import demo.market.domain.entity.Profit;
import java.util.List;

public interface ProfitRepository {
    void saveProfits(List<Profit> profits);

    List<Profit> findAll(ItemId entryId);
}
