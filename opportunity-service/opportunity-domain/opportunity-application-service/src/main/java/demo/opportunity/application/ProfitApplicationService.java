package demo.opportunity.application;

import lombok.RequiredArgsConstructor;

import demo.opportunity.application.ports.input.ProfitQueryHandler;
import demo.opportunity.application.ports.output.ProfitRepository;
import java.util.List;

@RequiredArgsConstructor
public final class ProfitApplicationService implements ProfitQueryHandler {
    private final ProfitRepository profits;
    private final ProfitDataMapper mapper = new ProfitDataMapper();

    @Override
    public List<ProfitResult> find(final ProfitQuery query) {
        return profits.findAll(query.entryId()).stream().map(mapper::toResult).toList();
    }
}
