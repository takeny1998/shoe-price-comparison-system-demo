package demo.market.domain;

import demo.market.domain.entity.Item;
import demo.market.domain.entity.Profit;
import java.time.Instant;
import java.util.List;

public interface MarketDomainService {
    List<Profit> releaseProfits(List<Item> current, Instant evaluatedAt);
}
