package demo.personal.dataaccess;

import demo.personal.application.ports.output.OpportunityRepository;
import demo.personal.domain.Opportunity;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcOpportunityRepository implements OpportunityRepository {
    private final JdbcTemplate sql;

    public JdbcOpportunityRepository(JdbcTemplate sql) {
        this.sql = sql;
    }

    @Override
    public Optional<Opportunity> find(String opportunityId) {
        return sql.query("select buying_won, selling_won from opportunity where opportunity_id = ?",
                (row, index) -> new Opportunity(opportunityId, row.getLong(1), row.getLong(2)), opportunityId)
                .stream().findFirst();
    }

    @Override
    public void save(Opportunity opportunity) {
        sql.update("insert into opportunity (opportunity_id, buying_won, selling_won) values (?, ?, ?)",
                opportunity.id(), opportunity.buyingWon(), opportunity.sellingWon());
    }
}
