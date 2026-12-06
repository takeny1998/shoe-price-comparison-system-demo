package demo.opportunity.application;

import demo.opportunity.application.mapper.ProfitDataMapper;

import lombok.RequiredArgsConstructor;

import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler;
import demo.opportunity.application.ports.output.repository.ProfitRepository;
import java.util.List;

@RequiredArgsConstructor
public final class ProfitApplicationService implements ProfitQueryHandler {
    private final ProfitRepository profits;
    private final ProfitDataMapper mapper = new ProfitDataMapper();

    @Override
    public List<ProfitFindResult> find(final ProfitQuery query) {
        return profits.findAll(query.entryId()).stream().map(mapper::toResult).toList();
    }
}
