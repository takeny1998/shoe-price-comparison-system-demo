package demo.replacement.dataaccess.adapter;

import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.dataaccess.entity.MarketOutboxEntity;
import demo.replacement.dataaccess.entity.CollectionOutboxEntity;
import demo.replacement.dataaccess.entity.ReplacementEntity;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ReplacementMemoryTransaction extends MemoryTransaction<ReplacementMemoryTransaction.State> {
    public ReplacementMemoryTransaction() {
        super(new State(), State::copy);
    }

    State state() {
        return currentState();
    }

    State writableState() {
        return currentWritableState();
    }

    record State(Map<ReplacementId, ReplacementEntity> replacements, Map<UUID, ReplacementId> flowIds,
                 MemoryOutbox<MarketOutboxEntity> market, MemoryOutbox<CollectionOutboxEntity> collection) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(replacements), new HashMap<>(flowIds), market.copy(), collection.copy());
        }
    }
}
