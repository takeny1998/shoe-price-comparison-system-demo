package demo.personal.domain;

public record QuoteRequest(Opportunity opportunity, String memberId, long discountWon) {
    public record Key(String opportunityId, String memberId) {}

    public Key key() {
        return new Key(opportunity.id(), memberId);
    }

    public Quote calculate() {
        if (discountWon < 0 || discountWon > opportunity.buyingWon()) {
            return new Quote.Rejected(key(), "할인액이 구매 가격 범위를 벗어났습니다.");
        }
        long netCost = opportunity.buyingWon() - discountWon;
        return new Quote.Calculated(key(), netCost, opportunity.sellingWon() - netCost);
    }
}
