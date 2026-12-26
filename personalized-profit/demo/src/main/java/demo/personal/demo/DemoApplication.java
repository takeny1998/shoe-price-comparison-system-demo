package demo.personal.demo;

import demo.personal.application.Notifications;
import demo.personal.application.QuoteRequests;
import demo.personal.domain.Member;
import demo.personal.domain.Opportunity;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class DemoApplication {
    public static void main(String[] args) {
        run(System.out);
    }

    static void run(PrintStream output) {
        var opportunity = new Opportunity("상품-1", 100_000, 150_000);
        var members = List.of(
                new Member("A", true, 5_000, 50_000, true),
                new Member("B", true, 0, 60_000, true),
                new Member("C", false, 10_000, 30_000, true));
        var byId = members.stream().collect(Collectors.toMap(Member::id, Function.identity()));
        var requests = new ArrayList<QuoteRequest>();
        new QuoteRequests().request(opportunity, members, requests::add);
        output.printf("공개 차액 %d원%n", opportunity.spreadWon());
        output.printf("회원 %d명 중 견적 요청 %d건%n", members.size(), requests.size());

        var notifications = new Notifications();
        for (var request : requests) {
            var quote = request.calculate();
            var result = notifications.evaluate(quote, byId.get(request.memberId()));
            String amount = switch (quote) {
                case Quote.Calculated value -> value.profitWon() + "원";
                case Quote.Rejected failure -> failure.reason();
            };
            String decision = switch (result.decision()) {
                case ELIGIBLE -> "전달 적격";
                case BELOW_MINIMUM -> "최소 수익 미달";
                case NO_DESTINATION -> "전달 대상 없음";
                case NO_PROFIT -> "양수 수익 없음";
                case UNSUBSCRIBED -> "구독 해제";
                case QUOTE_REJECTED -> "견적 거절";
            };
            output.printf("회원 %s 수익 %s, 기준 %d원, %s%n",
                    request.memberId(), amount, result.minimumProfitWon(), decision);
        }
        var sent = notifications.deliverPending(quote -> {
            output.printf("회원 %s 모의 전달 완료%n", quote.key().memberId());
            return true;
        });
        output.printf("전달 %d건%n", sent.size());
    }
}
