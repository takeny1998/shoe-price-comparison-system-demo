package demo.market.application;

import demo.market.application.ports.input.service.ProfitApplicationService;
import demo.market.application.ports.output.repository.ProfitRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@RequiredArgsConstructor
@Service
public class ProfitApplicationServiceImpl implements ProfitApplicationService {
    private final ProfitRepository profits;

    @Override
    @Transactional(readOnly = true)
    public List<ProfitFindResult> find(final ProfitQuery query) {
        return profits.findAllByItemId(query.itemId());
    }
}
