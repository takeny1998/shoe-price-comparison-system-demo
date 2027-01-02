package demo.market.domain.valueobject;

import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.entity.ItemHistory;
import java.util.Map;

public final class PreviousUpdates {
    private final Map<UpdateId, UpdateStatus> statuses;

    public PreviousUpdates(final Map<UpdateId, UpdateStatus> statuses) {
        this.statuses = Map.copyOf(statuses);
    }

    public boolean canRestore(final ItemHistory history) {
        return !history.active() || statuses.get(history.previousUpdateId()) == UpdateStatus.COMPLETED;
    }
}
