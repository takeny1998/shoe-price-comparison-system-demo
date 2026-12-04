package kr.system.reselling.shoes.service.opportunity.domain.mapper;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.entity.Profit;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification.NotificationEventPayload;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification.NotificationEventProfit;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.ProfitRepository.SearchCriteria;
import org.springframework.stereotype.Component;

@Component
public class ProfitDataMapper {

    public @NonNull NotificationEventPayload toNotificationPayload(final @NonNull Profit profit) {
        return NotificationEventPayload.builder()
                .articleId(profit.getArticleVariant().articleId())
                .sizeId(profit.getArticleVariant().sizeId())
                .profit(toEventProfit(profit))
                .createdAt(profit.getCreatedAt())
                .build();
    }

    private static @NonNull NotificationEventProfit toEventProfit(final @NonNull Profit profit) {
        return NotificationEventProfit.builder()
                .profitId(profit.getId().getValue())
                .sellingMarketCode(profit.getSellingMarketId().marketCode())
                .sellingMarketProductCode(profit.getSellingMarketId().marketProductCode())
                .buyingMarketCode(profit.getBuyingMarketId().marketCode())
                .buyingMarketProductCode(profit.getBuyingMarketId().marketProductCode())
                .sellingObservationId(profit.getSellingObservationId().getValue())
                .buyingObservationId(profit.getBuyingObservationId().getValue())
                .sellingPrice(profit.getSellingPrice().getAmount())
                .buyingPrice(profit.getBuyingPrice().getAmount())
                .amount(profit.getAmount().getAmount())
                .createdAt(profit.getCreatedAt())
                .build();
    }

    public @NonNull SearchCriteria toSearchCriteria(final @NonNull ProfitQuery query) {
        return SearchCriteria.builder().minProfit(query.minProfit()).maxProfit(query.maxProfit()).createdAfter(query.createdAfter()).build();
    }

    public @NonNull ProfitFindResult toProfitResult(final @NonNull Profit profit) {
        return ProfitFindResult.builder()
                .profitId(profit.getId().getValue())
                .articleId(profit.getArticleVariant().articleId())
                .sizeId(profit.getArticleVariant().sizeId())
                .sellingMarketCode(profit.getSellingMarketId().marketCode())
                .sellingMarketProductCode(profit.getSellingMarketId().marketProductCode())
                .buyingMarketCode(profit.getBuyingMarketId().marketCode())
                .buyingMarketProductCode(profit.getBuyingMarketId().marketProductCode())
                .sellingPrice(profit.getSellingPrice().getAmount())
                .buyingPrice(profit.getBuyingPrice().getAmount())
                .amount(profit.getAmount().getAmount())
                .createdAt(profit.getCreatedAt())
                .build();
    }

}
