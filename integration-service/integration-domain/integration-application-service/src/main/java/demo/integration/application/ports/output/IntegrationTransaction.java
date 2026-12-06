package demo.integration.application.ports.output;

public interface IntegrationTransaction {
    void execute(Runnable operation);
}
