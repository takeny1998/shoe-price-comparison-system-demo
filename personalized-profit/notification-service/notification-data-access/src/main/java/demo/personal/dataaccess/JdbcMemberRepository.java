package demo.personal.dataaccess;

import demo.personal.application.ports.output.MemberRepository;
import demo.personal.domain.Member;
import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest.Key;
import demo.personal.domain.QuoteRequest;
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
    public Optional<PendingQuote> findForPendingQuote(Key key) {
        return sql.query("""
                select m.subscribed, m.discount_won, m.minimum_won, m.delivery_available,
                       q.discount_won as requested_discount, o.buying_won, o.selling_won
                from quote_request q join member_settings m on m.member_id = q.member_id
                join opportunity o on o.opportunity_id = q.opportunity_id
                where q.opportunity_id = ? and q.member_id = ? and not q.completed
                """, (row, index) -> {
            var opportunity = new Opportunity(key.opportunityId(), row.getLong("buying_won"), row.getLong("selling_won"));
            var request = new QuoteRequest(opportunity, key.memberId(), row.getLong("requested_discount"));
            var current = new Member(key.memberId(), row.getBoolean("subscribed"), row.getLong("discount_won"),
                    row.getLong("minimum_won"), row.getBoolean("delivery_available"));
            return new PendingQuote(request, current);
        }, key.opportunityId(), key.memberId()).stream().findFirst();
    }
}
