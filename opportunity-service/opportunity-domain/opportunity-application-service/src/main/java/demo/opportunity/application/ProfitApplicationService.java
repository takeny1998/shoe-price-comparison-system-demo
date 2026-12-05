package demo.opportunity.application;

import demo.opportunity.application.ports.input.ProfitQueryHandler;
import demo.opportunity.application.ports.output.ProfitRepository;
import java.util.List;

public final class ProfitApplicationService implements ProfitQueryHandler {
    private final ProfitRepository profits;
    private final ProfitDataMapper mapper = new ProfitDataMapper();

    public ProfitApplicationService(final ProfitRepository profits) {
        this.profits = profits;
    }

    @Override
    public List<ProfitResult> find(final ProfitQuery query) {
        return profits.findAll(query.entryId()).stream().map(mapper::toResult).toList();
    }
}
