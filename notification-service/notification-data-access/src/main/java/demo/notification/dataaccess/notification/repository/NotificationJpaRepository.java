package demo.notification.dataaccess.notification.repository;

import demo.notification.dataaccess.entity.MemberOpportunityId;
import demo.notification.dataaccess.notification.entity.NotificationEntity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, MemberOpportunityId> {}
