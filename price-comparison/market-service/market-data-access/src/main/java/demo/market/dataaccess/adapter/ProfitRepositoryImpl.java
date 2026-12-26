package demo.market.dataaccess.adapter;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.market.application.ports.output.repository.ProfitRepository;
import demo.market.dataaccess.repository.ComparisonJpaRepository;
import demo.market.domain.valueobject.ProfitId;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitRepositoryImpl implements ProfitRepository {
    private final ComparisonJpaRepository repository;

    @Override
    public List<ProfitFindResult> findAllByItemId(final ItemId itemId) {
        return repository.findProfitsByItemId(itemId.value()).stream()
                .map(row -> new ProfitFindResult(new ProfitId(row.getId()), new ItemId(row.getItemId()),
                        row.getBuyingMarketCode(), row.getSellingMarketCode(), new Money(row.getBuyingPrice()),
                        new Money(row.getSellingPrice()), new Money(row.getAmount()), row.getCreatedAt()))
                .toList();
    }
}
