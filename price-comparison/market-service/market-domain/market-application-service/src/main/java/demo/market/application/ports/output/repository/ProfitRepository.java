package demo.market.application.ports.output.repository;

import demo.common.domain.valueobject.ItemId;
import demo.market.application.ports.input.ProfitPublication.Candidate;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.market.domain.valueobject.ProfitId;

import java.util.List;

public interface ProfitRepository {
    List<ProfitFindResult> findAllByItemId(ItemId itemId);

    List<Candidate> findUnpublished();

    void markPublished(ProfitId id);
}
