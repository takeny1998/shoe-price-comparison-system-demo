package demo.market.application;

import demo.market.application.mapper.ProfitDataMapper;

import lombok.RequiredArgsConstructor;

import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.market.application.ports.output.repository.ProfitRepository;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ProfitApplicationService implements ProfitQueryHandler {
    private final ProfitRepository profits;
    private final ProfitDataMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<ProfitFindResult> find(final ProfitQuery query) {
        return profits.findAll(query.entryId()).stream().map(mapper::toResult).toList();
    }
}
