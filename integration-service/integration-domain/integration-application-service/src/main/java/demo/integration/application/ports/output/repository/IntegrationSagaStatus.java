package demo.integration.application.ports.output.repository;

public enum IntegrationSagaStatus {
    STARTED, PROCESSING, COMPENSATING, COMPLETED, CANCELLED
}
