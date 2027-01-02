package demo.market.application.ports.output.repository;

import demo.common.domain.valueobject.ItemId;
import demo.market.application.ports.input.service.ProfitApplicationService.ProfitFindResult;

import java.util.List;

public interface ProfitRepository {
    List<ProfitFindResult> findAllByItemId(ItemId itemId);
}
