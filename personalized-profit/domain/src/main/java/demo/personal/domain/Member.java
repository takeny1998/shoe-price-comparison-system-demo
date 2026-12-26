package demo.personal.domain;

public record Member(String id, boolean subscribed, long discountWon, long minimumProfitWon,
                     boolean deliveryAvailable) {
    public Member {
        if (id.isBlank() || minimumProfitWon < 0) {
            throw new IllegalArgumentException("회원 식별자가 필요하며 기준 금액은 음수일 수 없습니다.");
        }
    }
}
