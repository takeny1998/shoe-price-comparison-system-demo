package demo.personal.dataaccess;

import demo.personal.application.ports.output.OpportunityRepository;
import demo.personal.domain.Opportunity;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

public final class JdbcOpportunityRepository implements OpportunityRepository {
    private final JdbcTemplate sql;

    public JdbcOpportunityRepository(JdbcTemplate sql) {
        this.sql = sql;
    }

    @Override
    public Optional<Opportunity> find(String opportunityId) {
        return sql
                .query(
                        "select buying_won, selling_won from opportunity where opportunity_id = ?",
                        (row, index) ->
                                Opportunity.builder()
                                        .id(opportunityId)
                                        .buyingWon(row.getLong(1))
                                        .sellingWon(row.getLong(2))
                                        .build(),
                        opportunityId)
                .stream()
                .findFirst();
    }

    @Override
    public void save(Opportunity opportunity) {
        sql.update(
                "insert into opportunity (opportunity_id, buying_won, selling_won) values (?, ?,"
                    + " ?)",
                opportunity.id(),
                opportunity.buyingWon(),
                opportunity.sellingWon());
    }
}
