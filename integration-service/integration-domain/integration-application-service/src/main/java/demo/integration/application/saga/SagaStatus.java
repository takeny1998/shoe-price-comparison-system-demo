package demo.integration.application.saga;

public enum SagaStatus {
    STARTED, PROCESSING, COMPENSATING, COMPLETED, CANCELLED
}
