package demo.common.messaging;

record MemoryOutboxMessage(MessageEnvelope<?> message, OutboxStatus status) {}
