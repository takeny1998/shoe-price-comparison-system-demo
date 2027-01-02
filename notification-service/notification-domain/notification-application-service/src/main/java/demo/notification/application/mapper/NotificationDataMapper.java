package demo.notification.application.mapper;

import demo.notification.application.ports.input.message.listener.NotificationMessageListener.MarketPrices;
import demo.notification.application.ports.input.service.MemberApplicationService.Change;
import demo.notification.application.ports.output.repository.MemberRepository.Subscriber;
import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;

import org.springframework.stereotype.Component;

@Component
public final class NotificationDataMapper {
    public Member toMember(final Change change) {
        return Member.builder()
                .id(change.memberId())
                .subscribed(change.subscribed())
                .discountWon(change.discountWon())
                .minimumProfitWon(change.minimumProfitWon())
                .deliveryAvailable(change.deliveryAvailable())
                .build();
    }

    public Opportunity toOpportunity(final MarketPrices prices) {
        return Opportunity.builder()
                .id(prices.opportunityId())
                .buyingWon(prices.buyingWon())
                .sellingWon(prices.sellingWon())
                .build();
    }

    public QuoteRequest toQuoteRequest(final Opportunity opportunity, final Subscriber subscriber) {
        return QuoteRequest.builder()
                .opportunity(opportunity)
                .memberId(subscriber.memberId())
                .discountWon(subscriber.discountWon())
                .build();
    }
}
