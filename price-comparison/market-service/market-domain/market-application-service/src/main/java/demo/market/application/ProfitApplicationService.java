package demo.market.application;

import demo.market.application.mapper.ProfitDataMapper;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.market.application.ports.output.repository.ProfitRepository;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.Profit;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Validated
@RequiredArgsConstructor
public class ProfitApplicationService implements ProfitQueryHandler {
    private final ProfitRepository profits;
    private final ProfitDataMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<ProfitFindResult> find(final ProfitQuery query) {
        final List<ProfitFindResult> results = new ArrayList<>();
        for (final Comparison comparison : profits.findAll(query.itemId())) {
            for (final Profit profit : comparison.profits()) {
                if (profit.itemId().equals(query.itemId())) {
                    results.add(mapper.toResult(profit, comparison.createdAt()));
                }
            }
        }
        return results;
    }
}
