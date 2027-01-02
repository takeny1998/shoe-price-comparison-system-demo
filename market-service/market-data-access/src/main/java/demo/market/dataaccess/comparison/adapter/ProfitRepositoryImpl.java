package demo.market.dataaccess.comparison.adapter;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.application.ports.input.service.ProfitApplicationService.ProfitFindResult;
import demo.market.application.ports.output.repository.ProfitRepository;
import demo.market.dataaccess.comparison.repository.ComparisonJpaRepository;
import demo.market.domain.valueobject.ProfitId;
import demo.market.domain.valueobject.UpdateId;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;

@RequiredArgsConstructor
@Component
public final class ProfitRepositoryImpl implements ProfitRepository {
    private final ComparisonJpaRepository repository;

    @Override
    public List<ProfitFindResult> findAllByItemId(final ItemId itemId) {
        return repository.findProfitsByItemId(itemId.value()).stream()
                .map(
                        row ->
                                ProfitFindResult.builder()
                                        .id(new ProfitId(row.getId()))
                                        .itemId(new ItemId(row.getItemId()))
                                        .buyingUpdateId(new UpdateId(row.getBuyingUpdateId()))
                                        .sellingUpdateId(new UpdateId(row.getSellingUpdateId()))
                                        .buyingMarketCode(row.getBuyingMarketCode())
                                        .sellingMarketCode(row.getSellingMarketCode())
                                        .buyingPrice(new Money(row.getBuyingPrice()))
                                        .sellingPrice(new Money(row.getSellingPrice()))
                                        .amount(new Money(row.getAmount()))
                                        .createdAt(row.getCreatedAt())
                                        .build())
                .toList();
    }
}
