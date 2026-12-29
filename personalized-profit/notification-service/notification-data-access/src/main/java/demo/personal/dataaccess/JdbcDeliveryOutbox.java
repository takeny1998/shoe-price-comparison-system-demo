package demo.personal.dataaccess;

import demo.personal.application.ports.output.DeliveryOutbox;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest.Key;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcDeliveryOutbox implements DeliveryOutbox {
    private final JdbcTemplate sql;

    public JdbcDeliveryOutbox(JdbcTemplate sql) {
        this.sql = sql;
    }

    @Override
    public void enqueue(Key key) {
        sql.update("insert into delivery_outbox (opportunity_id, member_id) values (?, ?)",
                key.opportunityId(), key.memberId());
    }

    @Override
    public List<Quote.Calculated> pending() {
        return sql.query("""
                select n.opportunity_id, n.member_id, n.net_cost_won, n.profit_won
                from delivery_outbox d join notification n
                  on n.opportunity_id = d.opportunity_id and n.member_id = d.member_id
                where not d.delivered order by d.delivery_order
                """, (row, index) -> new Quote.Calculated(
                new Key(NotificationColumns.text(row, "opportunity_id"), NotificationColumns.text(row, "member_id")),
                row.getLong("net_cost_won"), row.getLong("profit_won")));
    }

    @Override
    public void complete(Key key) {
        sql.update("update delivery_outbox set delivered = true where opportunity_id = ? and member_id = ?",
                key.opportunityId(), key.memberId());
    }
}
