package demo.market.dataaccess.adapter;

import demo.common.domain.valueobject.ReplacementId;
import demo.market.dataaccess.entity.ItemEntity;
import demo.market.dataaccess.entity.ComparisonEntity;
import demo.market.dataaccess.entity.ReplacementOutboxEntity;
import demo.market.dataaccess.entity.UpdateEntity;
import demo.market.domain.valueobject.MarketItemId;
import demo.market.domain.valueobject.ComparisonId;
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
                 Map<ComparisonId, ComparisonEntity> comparisons, MemoryOutbox<ReplacementOutboxEntity> pendingResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(updates), new HashMap<>(items), new HashMap<>(comparisons), pendingResponses.copy());
        }
    }
}
