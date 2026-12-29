package demo.personal.dataaccess;

import demo.personal.application.ports.output.MemberRepository;
import demo.personal.domain.Member;
import demo.personal.domain.QuoteRequest.Key;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcMemberRepository implements MemberRepository {
    private final JdbcTemplate sql;

    public JdbcMemberRepository(JdbcTemplate sql) {
        this.sql = sql;
    }

    @Override
    public void save(Member member) {
        sql.update("""
                merge into member_settings (member_id, subscribed, discount_won, minimum_won, delivery_available)
                key (member_id) values (?, ?, ?, ?, ?)
                """, member.id(), member.subscribed(), member.discountWon(), member.minimumProfitWon(),
                member.deliveryAvailable());
    }

    @Override
    public List<Subscriber> findUnrequestedSubscribers(String opportunityId) {
        return sql.query("""
                select m.member_id, m.discount_won from member_settings m
                where m.subscribed and not exists (
                    select 1 from quote_request q
                    where q.opportunity_id = ? and q.member_id = m.member_id
                )
                order by m.member_id
                """, (row, index) -> new Subscriber(NotificationColumns.text(row, "member_id"),
                row.getLong("discount_won")), opportunityId);
    }

    @Override
    public Optional<Member> findForPendingQuote(Key key) {
        return sql.query("""
                select m.subscribed, m.discount_won, m.minimum_won, m.delivery_available
                from quote_request q join member_settings m on m.member_id = q.member_id
                where q.opportunity_id = ? and q.member_id = ? and not q.completed
                """, (row, index) -> new Member(key.memberId(), row.getBoolean("subscribed"),
                row.getLong("discount_won"), row.getLong("minimum_won"), row.getBoolean("delivery_available")),
                key.opportunityId(), key.memberId()).stream().findFirst();
    }
}
