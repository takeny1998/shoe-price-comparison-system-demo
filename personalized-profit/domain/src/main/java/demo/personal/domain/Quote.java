package demo.personal.domain;

public sealed interface Quote {
    QuoteRequest.Key key();

    default void requireMatchingMember(Member member) {
        if (!key().memberId().equals(member.id())) {
            throw new IllegalArgumentException("견적을 요청한 회원과 평가 대상이 다릅니다.");
        }
    }

    record Calculated(QuoteRequest.Key key, long netCostWon, long profitWon) implements Quote {}

    record Rejected(QuoteRequest.Key key, String reason) implements Quote {}
}
