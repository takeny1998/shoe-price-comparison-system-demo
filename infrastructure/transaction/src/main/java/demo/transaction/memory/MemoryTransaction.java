package demo.transaction.memory;

import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public abstract class MemoryTransaction<S> {
    private final UnaryOperator<S> prepare;
    private final Runnable beforeCommit;
    private S state;

    protected MemoryTransaction(final S initialState, final UnaryOperator<S> prepare) {
        this(initialState, prepare, () -> {});
    }

    protected MemoryTransaction(final S initialState, final UnaryOperator<S> prepare,
                                final Runnable beforeCommit) {
        this.state = initialState;
        this.prepare = prepare;
        this.beforeCommit = beforeCommit;
    }

    protected final S currentState() {
        return state;
    }

    protected final void replaceState(final S nextState) {
        state = nextState;
    }

    protected final synchronized <T> T executeTransaction(final Supplier<T> operation) {
        final S previous = state;
        state = prepare.apply(previous);
        boolean committed = false;
        try {
            final T result = operation.get();
            beforeCommit.run();
            committed = true;
            return result;
        } finally {
            if (!committed) {
                state = previous;
            }
        }
    }

    protected final void executeTransaction(final Runnable operation) {
        executeTransaction(() -> {
            operation.run();
            return true;
        });
    }
}
