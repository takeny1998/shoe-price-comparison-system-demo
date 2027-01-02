package demo.notification.dataaccess.repository;

import demo.notification.dataaccess.entity.OpportunityEntity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OpportunityJpaRepository extends JpaRepository<OpportunityEntity, String> {}
