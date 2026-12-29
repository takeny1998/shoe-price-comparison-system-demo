package demo.personal.dataaccess;

import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;
import demo.personal.domain.QuoteRequest.Key;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcQuoteRequestOutbox implements QuoteRequestOutbox {
    private final JdbcTemplate sql;

    public JdbcQuoteRequestOutbox(JdbcTemplate sql) {
        this.sql = sql;
    }

    @Override
    public void enqueue(QuoteRequest request) {
        sql.update("insert into quote_request (opportunity_id, member_id, discount_won) values (?, ?, ?)",
                request.opportunity().id(), request.memberId(), request.discountWon());
    }

    @Override
    public List<QuoteRequest> pending() {
        return sql.query("""
                select q.opportunity_id, q.member_id, q.discount_won, o.buying_won, o.selling_won
                from quote_request q join opportunity o on o.opportunity_id = q.opportunity_id
                where not q.completed order by q.request_order
                """, (row, index) -> new QuoteRequest(new Opportunity(NotificationColumns.text(row, "opportunity_id"),
                row.getLong("buying_won"), row.getLong("selling_won")), NotificationColumns.text(row, "member_id"),
                row.getLong("discount_won")));
    }

    @Override
    public void complete(Key key) {
        sql.update("update quote_request set completed = true where opportunity_id = ? and member_id = ?",
                key.opportunityId(), key.memberId());
    }
}
