package demo.notification.domain.entity;

import demo.notification.domain.valueobject.PurchaseOffer;
import demo.notification.domain.valueobject.Quote;

import lombok.Builder;

@Builder
public record QuoteRequest(Opportunity opportunity, String memberId, long discountWon) {
    public record Key(String opportunityId, String memberId) {}

    public Key key() {
        return new Key(opportunity.id(), memberId);
    }

    public Basis pricedAt(final PurchaseOffer offer) {
        return new Basis(key(), offer.baseWon(), opportunity.sellingWon(), offer.bestDiscountWithin(discountWon));
    }

    public Basis fixedPrices() {
        return new Basis(key(), opportunity.buyingWon(), opportunity.sellingWon(), discountWon);
    }

    public Quote calculate() {
        return fixedPrices().calculate();
    }

    public record Basis(Key key, long baseWon, long sellingWon, long appliedDiscountWon) {
        public Quote calculate() {
            if (appliedDiscountWon < 0 || appliedDiscountWon > baseWon) {
                return Quote.Rejected.builder().key(key).reason("할인액이 구매 가격 범위를 벗어났습니다.").build();
            }
            final long netCost = baseWon - appliedDiscountWon;
            return Quote.Calculated.builder().key(key).netCostWon(netCost)
                    .profitWon(sellingWon - netCost).build();
        }
    }
}
