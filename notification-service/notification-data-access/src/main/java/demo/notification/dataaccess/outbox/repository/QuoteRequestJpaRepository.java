package demo.notification.dataaccess.outbox.repository;

import demo.notification.dataaccess.entity.MemberOpportunityId;
import demo.notification.dataaccess.outbox.entity.QuoteRequestEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuoteRequestJpaRepository extends JpaRepository<QuoteRequestEntity, MemberOpportunityId> {
    @Query("""
            select q from QuoteRequestEntity q join fetch q.opportunity
            where not q.completed order by q.requestOrder
            """)
    List<QuoteRequestEntity> findPending();

    @Query("""
            select q from QuoteRequestEntity q join fetch q.opportunity join fetch q.member
            where q.id = :id and not q.completed
            """)
    Optional<QuoteRequestEntity> findPendingWithMember(@Param("id") MemberOpportunityId id);
}
