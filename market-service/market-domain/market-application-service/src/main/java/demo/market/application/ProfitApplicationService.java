package demo.market.application;

import demo.market.application.ports.input.ProfitPublication;
import demo.market.application.ports.input.ProfitPublication.Candidate;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.market.application.ports.output.repository.ProfitRepository;
import demo.market.domain.valueobject.ProfitId;

import lombok.RequiredArgsConstructor;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@RequiredArgsConstructor
public class ProfitApplicationService implements ProfitQueryHandler, ProfitPublication {
    private final ProfitRepository profits;

    @Override
    @Transactional(readOnly = true)
    public List<ProfitFindResult> find(final ProfitQuery query) {
        return profits.findAllByItemId(query.itemId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Candidate> pending() {
        return profits.findUnpublished();
    }

    @Override
    @Transactional
    public void acknowledge(final ProfitId id) {
        profits.markPublished(id);
    }
}
