package demo.notification.dataaccess.member.repository;

import demo.notification.dataaccess.member.entity.MemberEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MemberJpaRepository extends JpaRepository<MemberEntity, String> {
    @Query("""
            select m from MemberEntity m
            where m.subscribed and not exists (
                select 1 from QuoteRequestEntity q
                where q.id.opportunityId = :opportunityId and q.id.memberId = m.memberId
            )
            order by m.memberId
            """)
    List<MemberEntity> findUnrequestedSubscribers(@Param("opportunityId") String opportunityId);
}
