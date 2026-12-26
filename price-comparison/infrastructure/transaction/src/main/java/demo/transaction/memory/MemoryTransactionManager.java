package demo.transaction.memory;

import org.jspecify.annotations.Nullable;
import org.springframework.transaction.InvalidIsolationLevelException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.SmartTransactionObject;

public final class MemoryTransactionManager extends AbstractPlatformTransactionManager {
    private final MemoryTransaction<?> storage;

    public MemoryTransactionManager(final MemoryTransaction<?> storage) {
        this.storage = storage;
    }

    @Override
    protected Object doGetTransaction() {
        return new Transaction(storage);
    }

    @Override
    protected boolean isExistingTransaction(final Object transaction) {
        return storage.active();
    }

    @Override
    protected void doBegin(final Object transaction, final TransactionDefinition definition) {
        final int isolation = definition.getIsolationLevel();
        if (isolation != TransactionDefinition.ISOLATION_DEFAULT
                && isolation != TransactionDefinition.ISOLATION_READ_COMMITTED) {
            throw new InvalidIsolationLevelException("메모리 저장은 READ_COMMITTED를 지원합니다.");
        }
        storage.begin(definition.isReadOnly());
    }

    @Override
    protected Object doSuspend(final Object transaction) {
        return storage.suspendCommitted();
    }

    @Override
    protected void doResume(final @Nullable Object transaction, final Object suspendedResources) {
        ((Runnable) suspendedResources).run();
    }

    @Override
    protected void doCommit(final DefaultTransactionStatus status) {
        storage.commit();
    }

    @Override
    protected void doRollback(final DefaultTransactionStatus status) {
        // 작업 상태는 확정 전까지 저장 상태와 분리되며 완료 정리에서 폐기된다.
    }

    @Override
    protected void doSetRollbackOnly(final DefaultTransactionStatus status) {
        storage.markRollbackOnly();
    }

    @Override
    protected void doCleanupAfterCompletion(final Object transaction) {
        storage.end();
    }

    private record Transaction(MemoryTransaction<?> storage) implements SmartTransactionObject {
        @Override
        public boolean isRollbackOnly() {
            return storage.isRollbackOnly();
        }
    }
}
