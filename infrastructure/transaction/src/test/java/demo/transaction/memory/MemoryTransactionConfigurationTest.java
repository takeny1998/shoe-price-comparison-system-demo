package demo.transaction.memory;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntSupplier;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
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
    void keepsJoinedWritesInvisibleUntilTheOuterTransactionCommits() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Wiring.class);
             ExecutorService reader = Executors.newSingleThreadExecutor()) {
            final Writer writer = context.getBean(Writer.class);
            final Counter counter = context.getBean(Counter.class);

            writer.writeAndJoin(() -> committedValue(reader, counter));
            assertEquals(2, committedValue(reader, counter));
        }
    }

    @Test
    void rejectsUnscopedWritesAndDiscardsCaughtJoinedFailures() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Wiring.class)) {
            final Writer writer = context.getBean(Writer.class);
            final Counter counter = context.getBean(Counter.class);

            assertThrows(IllegalTransactionStateException.class, counter::increment);
            assertThrows(IllegalTransactionStateException.class, writer::writeFromReadOnly);
            assertThrows(UnexpectedRollbackException.class, writer::catchJoinedFailure);
            assertEquals(0, counter.value());

            writer.writeAndJoin(() -> 0);
            assertEquals(2, counter.value());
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
        @Bean Counter counter() { return new Counter(); }

        @Bean Writer writer(final Counter counter, final JoinedWriter joined) {
            return new Writer(counter, joined);
        }

        @Bean JoinedWriter joined(final Counter counter) {
            return new JoinedWriter(counter);
        }

        @Bean TransactionManager transactionManager(final Counter counter) {
            return new MemoryTransactionManager(counter);
        }

        @Bean BeanFactoryTransactionAttributeSourceAdvisor advisor(final TransactionManager manager, final TransactionAdvisors advisors) {
            return advisors.constructAdvisor(manager, Writer.class, JoinedWriter.class);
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

    static final class Counter extends MemoryTransaction<Integer> {
        Counter() {
            super(0, UnaryOperator.identity());
        }

        int value() {
            return currentState();
        }

        void increment() {
            replaceState(value() + 1);
        }
    }
}
