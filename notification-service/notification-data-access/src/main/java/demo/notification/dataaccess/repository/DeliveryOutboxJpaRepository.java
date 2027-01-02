package demo.notification.dataaccess.repository;

import demo.notification.dataaccess.entity.DeliveryOutboxEntity;
import demo.notification.dataaccess.entity.MemberOpportunityId;
import demo.notification.dataaccess.entity.NotificationEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DeliveryOutboxJpaRepository extends JpaRepository<DeliveryOutboxEntity, MemberOpportunityId> {
    @Query("""
            select n from DeliveryOutboxEntity d join d.notification n
            where not d.delivered order by d.deliveryOrder
            """)
    List<NotificationEntity> findUndelivered();
}
