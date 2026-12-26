package demo.personal.domain;

public record Opportunity(String id, long buyingWon, long sellingWon) {
    public Opportunity {
        if (id.isBlank() || buyingWon <= 0 || sellingWon <= 0) {
            throw new IllegalArgumentException("기회 식별자와 양수인 두 시장 가격이 필요합니다.");
        }
    }

    public long spreadWon() {
        return sellingWon - buyingWon;
    }
}
