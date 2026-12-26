package demo.market.domain;

import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.Item;
import demo.market.domain.event.ComparisonEvent;
import java.util.List;

public interface ComparisonDomainService {
    ComparisonEvent compare(Comparison comparison, List<Item> current);
}
