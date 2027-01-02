package demo.notification.dataaccess.opportunity.repository;

import demo.notification.dataaccess.opportunity.entity.OpportunityEntity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OpportunityJpaRepository extends JpaRepository<OpportunityEntity, String> {}
