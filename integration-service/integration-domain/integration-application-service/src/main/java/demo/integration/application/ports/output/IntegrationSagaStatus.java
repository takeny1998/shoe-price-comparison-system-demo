package demo.integration.application.ports.output;

public enum IntegrationSagaStatus {
    STARTED, PROCESSING, COMPENSATING, COMPLETED, CANCELLED
}
