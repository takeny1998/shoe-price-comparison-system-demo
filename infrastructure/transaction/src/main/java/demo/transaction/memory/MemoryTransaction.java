package demo.transaction.memory;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.IllegalTransactionStateException;

public abstract class MemoryTransaction<S> {
    private final UnaryOperator<S> prepare;
    private final Runnable beforeCommit;
    private final ReentrantLock writeLock = new ReentrantLock();
    private final ThreadLocal<@Nullable Work<S>> current = new ThreadLocal<>();
    private volatile S committed;

    protected MemoryTransaction(final S initialState, final UnaryOperator<S> prepare) {
        this(initialState, prepare, () -> {});
    }

    protected MemoryTransaction(final S initialState, final UnaryOperator<S> prepare,
                                final Runnable beforeCommit) {
        this.committed = initialState;
        this.prepare = prepare;
        this.beforeCommit = beforeCommit;
    }

    protected final S currentState() {
        final Work<S> work = current.get();
        return work == null || work.readOnly ? committed : work.state;
    }

    protected final void replaceState(final S nextState) {
        if (active()) {
            writableWork().state = nextState;
        } else {
            committed = nextState;
        }
    }

    public final void write(final Runnable operation) {
        if (active()) {
            writableWork();
            operation.run();
            return;
        }
        executeTransaction(operation);
    }

    protected final synchronized <T> T executeTransaction(final Supplier<T> operation) {
        if (active()) {
            return operation.get();
        }
        begin(false);
        try {
            final T result = operation.get();
            commit();
            return result;
        } finally {
            end();
        }
    }

    protected final void executeTransaction(final Runnable operation) {
        executeTransaction(() -> {
            operation.run();
            return true;
        });
    }

    final boolean active() {
        return current.get() != null;
    }

    final void begin(final boolean readOnly) {
        if (readOnly) {
            current.set(new Work<>(committed, true));
            return;
        }
        writeLock.lock();
        try {
            current.set(new Work<>(prepare.apply(committed), false));
        } catch (RuntimeException | Error failure) {
            writeLock.unlock();
            throw failure;
        }
    }

    final void commit() {
        final Work<S> work = work();
        if (!work.readOnly) {
            beforeCommit.run();
            committed = work.state;
        }
    }

    final void end() {
        final Work<S> work = work();
        current.remove();
        if (!work.readOnly) {
            writeLock.unlock();
        }
    }

    final boolean isRollbackOnly() {
        return work().rollbackOnly;
    }

    final void markRollbackOnly() {
        work().rollbackOnly = true;
    }

    private Work<S> writableWork() {
        final Work<S> work = work();
        if (work.readOnly) {
            throw new IllegalTransactionStateException("읽기 전용 트랜잭션에서 저장할 수 없습니다.");
        }
        return work;
    }

    private Work<S> work() {
        final Work<S> work = current.get();
        if (work == null) {
            throw new IllegalTransactionStateException("활성 메모리 트랜잭션이 없습니다.");
        }
        return work;
    }

    private static final class Work<S> {
        private S state;
        private final boolean readOnly;
        private boolean rollbackOnly;

        private Work(final S state, final boolean readOnly) {
            this.state = state;
            this.readOnly = readOnly;
        }
    }
}
