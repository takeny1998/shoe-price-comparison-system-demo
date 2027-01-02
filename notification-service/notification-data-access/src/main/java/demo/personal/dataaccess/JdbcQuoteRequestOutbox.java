package demo.personal.dataaccess;

import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;
import demo.personal.domain.QuoteRequest.Key;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

public final class JdbcQuoteRequestOutbox implements QuoteRequestOutbox {
    private final JdbcTemplate sql;

    public JdbcQuoteRequestOutbox(JdbcTemplate sql) {
        this.sql = sql;
    }

    @Override
    public void enqueue(QuoteRequest request) {
        sql.update(
                "insert into quote_request (opportunity_id, member_id, discount_won) values (?, ?,"
                    + " ?)",
                request.opportunity().id(),
                request.memberId(),
                request.discountWon());
    }

    @Override
    public List<QuoteRequest> pending() {
        return sql.query(
                """
                select q.opportunity_id, q.member_id, q.discount_won, o.buying_won, o.selling_won
                from quote_request q join opportunity o on o.opportunity_id = q.opportunity_id
                where not q.completed order by q.request_order
                """,
                (row, index) ->
                        QuoteRequest.builder()
                                .opportunity(
                                        Opportunity.builder()
                                                .id(NotificationColumns.text(row, "opportunity_id"))
                                                .buyingWon(row.getLong("buying_won"))
                                                .sellingWon(row.getLong("selling_won"))
                                                .build())
                                .memberId(NotificationColumns.text(row, "member_id"))
                                .discountWon(row.getLong("discount_won"))
                                .build());
    }

    @Override
    public void complete(Key key) {
        sql.update(
                "update quote_request set completed = true where opportunity_id = ? and member_id ="
                    + " ?",
                key.opportunityId(),
                key.memberId());
    }
}
