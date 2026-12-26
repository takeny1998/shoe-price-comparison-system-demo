package demo.market.application.ports.output.repository;

import demo.common.domain.valueobject.ItemId;
import demo.market.domain.entity.Comparison;
import java.util.List;

public interface ProfitRepository {
    List<Comparison> findAll(ItemId itemId);
}
