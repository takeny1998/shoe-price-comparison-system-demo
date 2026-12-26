package demo.market.domain;

import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.entity.Item;
import demo.market.domain.entity.Update;
import demo.market.domain.event.UpdateEvent;
import demo.market.domain.event.UpdateConfirmedEvent;
import demo.market.domain.valueobject.UpdateId;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public interface UpdateDomainService {
    UpdateEvent createUpdate(Update update, List<Item> current);

    UpdateEvent cancelUpdate(Update update, List<Item> current, Map<UpdateId, UpdateStatus> predecessorStatuses);

    @Nullable UpdateConfirmedEvent confirmUpdate(Update update);
}
