package demo.notification.dataaccess.opportunity.adapter;

import demo.notification.application.ports.output.repository.OpportunityRepository;
import demo.notification.dataaccess.opportunity.mapper.OpportunityDataAccessMapper;
import demo.notification.dataaccess.opportunity.repository.OpportunityJpaRepository;
import demo.notification.domain.entity.Opportunity;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.Optional;

@RequiredArgsConstructor
@Component
public final class OpportunityRepositoryImpl implements OpportunityRepository {
    private final OpportunityJpaRepository repository;

    private final OpportunityDataAccessMapper mapper;

    @Override
    public Optional<Opportunity> find(final String opportunityId) {
        return repository.findById(opportunityId).map(mapper::toDomain);
    }

    @Override
    public void save(final Opportunity opportunity) {
        repository.save(mapper.toEntity(opportunity));
    }
}
