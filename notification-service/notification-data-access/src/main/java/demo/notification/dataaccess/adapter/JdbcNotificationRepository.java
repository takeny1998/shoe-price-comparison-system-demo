package demo.notification.dataaccess.adapter;

import demo.notification.application.ports.output.repository.NotificationRepository;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.event.NotificationEvaluatedEvent;
import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.valueobject.Quote;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

public final class JdbcNotificationRepository implements NotificationRepository {
    private final JdbcTemplate sql;

    public JdbcNotificationRepository(JdbcTemplate sql) {
        this.sql = sql;
    }

    @Override
    public Optional<Notification> find(Key key) {
        return sql
                .query(
                        """
                        select net_cost_won, profit_won, rejection, minimum_won, decision
                        from notification where opportunity_id = ? and member_id = ?
                        """,
                        (row, index) -> {
                            String reason = row.getString("rejection");
                            Quote quote =
                                    reason == null
                                            ? Quote.Calculated.builder()
                                                    .key(key)
                                                    .netCostWon(row.getLong("net_cost_won"))
                                                    .profitWon(row.getLong("profit_won"))
                                                    .build()
                                            : Quote.Rejected.builder()
                                                    .key(key)
                                                    .reason(reason)
                                                    .build();
                            return Notification.builder()
                                    .quote(quote)
                                    .minimumProfitWon(row.getLong("minimum_won"))
                                    .decision(
                                            NotificationDecision.valueOf(
                                                    NotificationColumns.text(row, "decision")))
                                    .build();
                        },
                        key.opportunityId(),
                        key.memberId())
                .stream()
                .findFirst();
    }

    @Override
    public void save(NotificationEvaluatedEvent event) {
        Notification notification = event.notification();
        Key key = notification.quote().key();
        switch (notification.quote()) {
            case Quote.Calculated result ->
                    sql.update(
                            """
                            insert into notification
                                (opportunity_id, member_id, net_cost_won, profit_won, minimum_won,
                                 decision, evaluated_at)
                            values (?, ?, ?, ?, ?, ?, ?)
                            """,
                            key.opportunityId(),
                            key.memberId(),
                            result.netCostWon(),
                            result.profitWon(),
                            notification.minimumProfitWon(),
                            notification.decision().name(),
                            event.occurredAt());
            case Quote.Rejected failure ->
                    sql.update(
                            """
                            insert into notification
                                (opportunity_id, member_id, rejection, minimum_won, decision, evaluated_at)
                            values (?, ?, ?, ?, ?, ?)
                            """,
                            key.opportunityId(),
                            key.memberId(),
                            failure.reason(),
                            notification.minimumProfitWon(),
                            notification.decision().name(),
                            event.occurredAt());
        }
    }
}
