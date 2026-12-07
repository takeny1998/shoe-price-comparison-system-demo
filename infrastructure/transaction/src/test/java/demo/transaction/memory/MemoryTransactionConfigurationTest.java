package demo.transaction.memory;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntSupplier;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.BeanFactoryTransactionAttributeSourceAdvisor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class MemoryTransactionConfigurationTest {
    @Test
    void routesTwoProxiesToTheirOwnManagersAndJoinsAnExistingWrite() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Wiring.class);
             ExecutorService reader = Executors.newSingleThreadExecutor()) {
            final Writer writer = context.getBean(Writer.class);
            final OtherWriter other = context.getBean(OtherWriter.class);
            final Counter first = context.getBean("first", Counter.class);
            final Counter second = context.getBean("second", Counter.class);

            writer.writeAndJoin(() -> committedValue(reader, first));
            assertEquals(2, first.value());
            assertEquals(1, first.commits.get());
            assertEquals(0, second.value());
            assertEquals(0, second.commits.get());

            other.write();
            assertEquals(1, second.value());
            assertEquals(1, second.commits.get());
            assertEquals(1, first.commits.get());
        }
    }

    @Test
    void discardsApplicationAndCommitFailuresAndReleasesTheResource() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Wiring.class)) {
            final Writer writer = context.getBean(Writer.class);
            final Counter first = context.getBean("first", Counter.class);

            assertThrows(IllegalTransactionStateException.class, first::increment);
            assertThrows(UnexpectedRollbackException.class, writer::catchJoinedFailure);
            assertEquals(0, first.value());
            assertEquals(0, first.commits.get());
            assertThrows(IllegalTransactionStateException.class, writer::writeFromReadOnly);
            first.failCommit.set(true);
            assertThrows(IllegalStateException.class, () -> writer.writeAndJoin(() -> 0));
            assertEquals(0, first.value());
            assertEquals(0, first.commits.get());

            first.failCommit.set(false);
            writer.writeAndJoin(() -> 0);
            assertEquals(2, first.value());
        }
    }

    private static int committedValue(final ExecutorService reader, final Counter counter) {
        try {
            return reader.submit(counter::value).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError(interrupted);
        } catch (ExecutionException | TimeoutException failure) {
            throw new AssertionError(failure);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @Import(MemoryTransactionConfiguration.class)
    static class Wiring {
        @Bean Counter first() { return new Counter(); }
        @Bean Counter second() { return new Counter(); }

        @Bean Writer writer(@Qualifier("first") final Counter first, final JoinedWriter joined) {
            return new Writer(first, joined);
        }

        @Bean JoinedWriter joined(@Qualifier("first") final Counter first) {
            return new JoinedWriter(first);
        }

        @Bean OtherWriter other(@Qualifier("second") final Counter second) {
            return new OtherWriter(second);
        }

        @Bean TransactionManager firstManager(@Qualifier("first") final Counter first) {
            return new MemoryTransactionManager(first);
        }

        @Bean TransactionManager secondManager(@Qualifier("second") final Counter second) {
            return new MemoryTransactionManager(second);
        }

        @Bean BeanFactoryTransactionAttributeSourceAdvisor firstAdvisor(
                @Qualifier("firstManager") final TransactionManager manager) {
            return TransactionAdvisors.forTypes(manager, Writer.class, JoinedWriter.class);
        }

        @Bean BeanFactoryTransactionAttributeSourceAdvisor secondAdvisor(
                @Qualifier("secondManager") final TransactionManager manager) {
            return TransactionAdvisors.forTypes(manager, OtherWriter.class);
        }
    }

    static class Writer {
        private final Counter counter;
        private final JoinedWriter joined;

        Writer(final Counter counter, final JoinedWriter joined) {
            this.counter = counter;
            this.joined = joined;
        }

        @Transactional(isolation = Isolation.READ_COMMITTED)
        public void writeAndJoin(final IntSupplier outsideRead) {
            counter.increment();
            joined.write(false);
            assertEquals(2, counter.value());
            assertEquals(0, outsideRead.getAsInt());
        }

        @Transactional
        public void catchJoinedFailure() {
            counter.increment();
            try {
                joined.write(true);
            } catch (IllegalArgumentException expected) {
                assertEquals(2, counter.value());
            }
        }

        @Transactional(readOnly = true)
        public void writeFromReadOnly() {
            counter.increment();
        }
    }

    static class JoinedWriter {
        private final Counter counter;

        JoinedWriter(final Counter counter) {
            this.counter = counter;
        }

        @Transactional
        public void write(final boolean fail) {
            counter.increment();
            if (fail) {
                throw new IllegalArgumentException("저장 중 실패");
            }
        }
    }

    static class OtherWriter {
        private final Counter counter;

        OtherWriter(final Counter counter) {
            this.counter = counter;
        }

        @Transactional
        public void write() {
            counter.increment();
        }
    }

    static final class Counter extends MemoryTransaction<Integer> {
        private final AtomicInteger commits;
        private final AtomicBoolean failCommit;

        Counter() {
            this(new AtomicInteger(), new AtomicBoolean());
        }

        private Counter(final AtomicInteger commits, final AtomicBoolean failCommit) {
            super(0, UnaryOperator.identity(), () -> {
                if (failCommit.get()) {
                    throw new IllegalStateException("확정 전 실패");
                }
                commits.incrementAndGet();
            });
            this.commits = commits;
            this.failCommit = failCommit;
        }

        int value() {
            return currentState();
        }

        void increment() {
            replaceState(value() + 1);
        }
    }
}
