package demo.opportunity.application.ports.output;

public interface OpportunityTransaction {
    void execute(Runnable operation);
}
