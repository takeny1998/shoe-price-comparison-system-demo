package demo.market.domain;

import demo.market.domain.entity.Item;
import demo.market.domain.entity.Update;
import demo.market.domain.event.UpdateCancelledEvent;
import demo.market.domain.event.UpdateEvent;
import demo.market.domain.valueobject.PreviousUpdates;
import java.util.List;

public interface UpdateDomainService {
    UpdateEvent createUpdate(Update update, List<Item> current);

    UpdateCancelledEvent cancelUpdate(Update update, List<Item> current, PreviousUpdates predecessors);

    UpdateEvent confirmUpdate(Update update);
}
