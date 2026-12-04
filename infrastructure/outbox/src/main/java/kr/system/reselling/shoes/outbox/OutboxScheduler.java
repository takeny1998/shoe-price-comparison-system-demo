package kr.system.reselling.shoes.outbox;

public interface OutboxScheduler {
    void processOutboxMessage();
}
