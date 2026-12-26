package demo.transaction.memory;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.IllegalTransactionStateException;

public abstract class MemoryTransaction<S> {
    private final UnaryOperator<S> prepare;
    private final ReentrantLock writeLock = new ReentrantLock();
    private final ThreadLocal<@Nullable Work<S>> current = new ThreadLocal<>();
    private volatile S committed;

    protected MemoryTransaction(final S initialState, final UnaryOperator<S> prepare) {
        this.committed = initialState;
        this.prepare = prepare;
    }

    protected final S currentState() {
        final @Nullable Work<S> work = current.get();
        if (work == null) {
            return committed;
        }
        if (work.readOnly || work.completed) {
            return committed;
        }
        return work.state;
    }

    protected final S currentWritableState() {
        return writableWork().state;
    }

    protected final void replaceState(final S nextState) {
        writableWork().state = nextState;
    }

    private Work<S> writableWork() {
        final Work<S> work = work();
        if (work.completed) {
            throw new IllegalTransactionStateException("이미 확정된 트랜잭션에는 저장할 수 없습니다.");
        }
        if (work.readOnly) {
            throw new IllegalTransactionStateException("읽기 전용 트랜잭션에서 저장할 수 없습니다.");
        }
        return work;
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
            committed = work.state;
        }
        work.completed = true;
    }

    final Runnable suspendCommitted() {
        final Work<S> work = work();
        if (!work.completed) {
            throw new IllegalTransactionStateException("확정 이전의 메모리 트랜잭션 중단은 지원하지 않습니다.");
        }
        current.remove();
        return () -> current.set(work);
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

    private Work<S> work() {
        final @Nullable Work<S> work = current.get();
        if (work == null) {
            throw new IllegalTransactionStateException("활성 메모리 트랜잭션이 없습니다.");
        }
        return work;
    }

    private static final class Work<S> {
        private S state;
        private final boolean readOnly;
        private boolean rollbackOnly;
        private boolean completed;

        private Work(final S state, final boolean readOnly) {
            this.state = state;
            this.readOnly = readOnly;
        }
    }
}
