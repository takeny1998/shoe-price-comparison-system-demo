package demo.notification.dataaccess.repository;

import demo.notification.dataaccess.entity.MemberOpportunityId;
import demo.notification.dataaccess.entity.NotificationEntity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, MemberOpportunityId> {}
