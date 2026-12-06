package demo.opportunity.application.ports.output.transaction;

public interface OpportunityTransaction {
    void execute(Runnable operation);
}
