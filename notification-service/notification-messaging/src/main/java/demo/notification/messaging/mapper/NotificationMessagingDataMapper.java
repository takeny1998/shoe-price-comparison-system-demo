package demo.notification.messaging.mapper;

import demo.common.messaging.MarketMessages.ProfitFound;
import demo.notification.application.ports.input.service.QuoteRequestHandler.MarketPrices;

import org.springframework.stereotype.Component;

@Component
public final class NotificationMessagingDataMapper {
    public MarketPrices toMarketPrices(ProfitFound payload) {
        return MarketPrices.builder()
                .opportunityId(payload.profitId().toString())
                .buyingWon(payload.buyingPrice().longValueExact())
                .sellingWon(payload.sellingPrice().longValueExact())
                .build();
    }
}
