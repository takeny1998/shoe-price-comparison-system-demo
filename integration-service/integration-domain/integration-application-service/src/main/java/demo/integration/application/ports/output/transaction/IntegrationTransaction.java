package demo.integration.application.ports.output.transaction;

public interface IntegrationTransaction {
    void execute(Runnable operation);
}
