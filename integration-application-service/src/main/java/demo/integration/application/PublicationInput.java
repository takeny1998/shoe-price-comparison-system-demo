package demo.integration.application;

import demo.integration.domain.PublicationRound.Input;

public interface PublicationInput {
    void start(Input input);
    void onContribution(String roundId, boolean accepted);
    void onApproval(String roundId, boolean accepted);
    void onRelease(String roundId);
    void onCompensation(String roundId);
}
