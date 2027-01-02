package demo.personal.application.ports.output;

import demo.personal.domain.Opportunity;
import java.util.Optional;

public interface OpportunityRepository {
    Optional<Opportunity> find(String opportunityId);
    void save(Opportunity opportunity);
}
