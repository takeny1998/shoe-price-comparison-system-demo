package demo.market.dataaccess.adapter;

import demo.common.domain.valueobject.ReplacementId;
import demo.market.dataaccess.entity.ItemEntity;
import demo.market.dataaccess.entity.ProfitEntity;
import demo.market.dataaccess.entity.ReplacementOutboxEntity;
import demo.market.dataaccess.entity.UpdateEntity;
import demo.market.domain.valueobject.MarketItemId;
import demo.market.domain.valueobject.ProfitId;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;

public final class MarketMemoryTransaction extends MemoryTransaction<MarketMemoryTransaction.State> {
    public MarketMemoryTransaction() {
        super(new State(), State::copy);
    }

    State state() {
        return currentState();
    }

    State writableState() {
        return currentWritableState();
    }

    record State(Map<ReplacementId, UpdateEntity> updates, Map<MarketItemId, ItemEntity> items,
                 Map<ProfitId, ProfitEntity> profits, MemoryOutbox<ReplacementOutboxEntity> pendingResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(updates), new HashMap<>(items), new HashMap<>(profits), pendingResponses.copy());
        }
    }
}
