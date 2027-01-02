package demo.notification.dataaccess.adapter;

import demo.notification.application.ports.output.repository.MemberRepository;
import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Optional;

public final class JdbcMemberRepository implements MemberRepository {
    private final JdbcTemplate sql;

    public JdbcMemberRepository(JdbcTemplate sql) {
        this.sql = sql;
    }

    @Override
    public void save(Member member) {
        sql.update(
                """
                merge into member_settings (member_id, subscribed, discount_won, minimum_won, delivery_available)
                key (member_id) values (?, ?, ?, ?, ?)
                """,
                member.id(),
                member.subscribed(),
                member.discountWon(),
                member.minimumProfitWon(),
                member.deliveryAvailable());
    }

    @Override
    public List<Subscriber> findUnrequestedSubscribers(String opportunityId) {
        return sql.query(
                """
                select m.member_id, m.discount_won from member_settings m
                where m.subscribed and not exists (
                    select 1 from quote_request q
                    where q.opportunity_id = ? and q.member_id = m.member_id
                )
                order by m.member_id
                """,
                (row, index) ->
                        Subscriber.builder()
                                .memberId(NotificationColumns.text(row, "member_id"))
                                .discountWon(row.getLong("discount_won"))
                                .build(),
                opportunityId);
    }

    @Override
    public Optional<PendingQuote> findForPendingQuote(Key key) {
        return sql
                .query(
                        """
                        select m.subscribed, m.discount_won, m.minimum_won, m.delivery_available,
                               q.discount_won as requested_discount, o.buying_won, o.selling_won
                        from quote_request q join member_settings m on m.member_id = q.member_id
                        join opportunity o on o.opportunity_id = q.opportunity_id
                        where q.opportunity_id = ? and q.member_id = ? and not q.completed
                        """,
                        (row, index) -> {
                            Opportunity opportunity =
                                    Opportunity.builder()
                                            .id(key.opportunityId())
                                            .buyingWon(row.getLong("buying_won"))
                                            .sellingWon(row.getLong("selling_won"))
                                            .build();
                            QuoteRequest request =
                                    QuoteRequest.builder()
                                            .opportunity(opportunity)
                                            .memberId(key.memberId())
                                            .discountWon(row.getLong("requested_discount"))
                                            .build();
                            Member current =
                                    Member.builder()
                                            .id(key.memberId())
                                            .subscribed(row.getBoolean("subscribed"))
                                            .discountWon(row.getLong("discount_won"))
                                            .minimumProfitWon(row.getLong("minimum_won"))
                                            .deliveryAvailable(row.getBoolean("delivery_available"))
                                            .build();
                            return PendingQuote.builder().request(request).current(current).build();
                        },
                        key.opportunityId(),
                        key.memberId())
                .stream()
                .findFirst();
    }
}
