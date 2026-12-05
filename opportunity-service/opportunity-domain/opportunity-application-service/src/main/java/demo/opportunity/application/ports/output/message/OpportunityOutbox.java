package demo.opportunity.application.ports.output.message;

import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitView;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpportunityOutbox {
    record ContributionResponse(UUID sagaId, UUID integrationId, String status, List<String> reasons) {}
    record Candidate(ProfitView profit) {}

    Optional<ContributionResponse> nextResponse();
    void delivered(ContributionResponse response);
    Optional<Candidate> nextCandidate();
    void delivered(Candidate candidate);
}
