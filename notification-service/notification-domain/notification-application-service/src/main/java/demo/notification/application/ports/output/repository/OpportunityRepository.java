package demo.notification.application.ports.output.repository;

import demo.notification.domain.entity.Opportunity;

import java.util.Optional;

public interface OpportunityRepository {
    Optional<Opportunity> find(String opportunityId);
    void save(Opportunity opportunity);
}
