package demo.outbox;

public interface OutboxScheduler {
    void processOutboxMessage();
}
