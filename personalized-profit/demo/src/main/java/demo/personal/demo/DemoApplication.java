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
        run(System.out, args);
    }

    static void run(PrintStream output, String... args) {
        if (args.length != 0 && (args.length != 5 || !args[0].equals("member")
                || !args[3].matches("[01]") || !args[4].matches("[012]"))) {
            throw new IllegalArgumentException("member 회원A할인 회원B최소수익 회원C구독(0/1) 회원A상황(0/1/2)");
        }
        long discount = args.length == 0 ? 5_000 : Long.parseLong(args[1]);
        long minimum = args.length == 0 ? 60_000 : Long.parseLong(args[2]);
        boolean subscribed = args.length != 0 && args[3].equals("1");
        String situation = args.length == 0 ? "0" : args[4];
        var opportunity = new Opportunity("상품-1", 100_000, 150_000);
        var members = List.of(
                new Member("A", true, discount, 50_000, true),
                new Member("B", true, 0, minimum, true),
                new Member("C", subscribed, 10_000, 30_000, true));
        var byId = members.stream().collect(Collectors.toMap(Member::id, Function.identity()));
        var requests = new ArrayList<QuoteRequest>();
        new QuoteRequests().request(opportunity, members, requests::add);
        if (args.length > 0) {
            output.printf("구매 %d원 · 판매 %d원  →  ", opportunity.buyingWon(), opportunity.sellingWon());
        }
        output.printf("공개 차액 %d원%n", opportunity.spreadWon());
        output.printf("회원 %d명 중 견적 요청 %d건%n", members.size(), requests.size());

        if (args.length > 0) {
            output.println("  계산 대상  →  " + requests.stream().map(QuoteRequest::memberId).toList());
        }
        if (situation.equals("2")) {
            output.println("  회원 A가 견적을 기다리던 중 구독을 해제했습니다.");
            byId.put("A", new Member("A", false, discount, 50_000, true));
        }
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
        Notifications.Delivery success = quote -> {
            output.printf("회원 %s 모의 전달 완료%n", quote.key().memberId());
            return true;
        };
        var sent = notifications.deliverPending(quote -> {
            if (situation.equals("1") && quote.key().memberId().equals("A")) {
                output.println("회원 A 모의 전달 실패");
                return false;
            }
            return success.send(quote);
        });
        output.printf("전달 %d건%n", sent.size());
        if (situation.equals("1")) {
            var retried = notifications.deliverPending(success);
            output.printf("미전달 건만 다시 시도  →  추가 전달 %d건%n", retried.size());
        }
        if (args.length > 0) {
            output.println("코드 보기  →  QuoteRequests.request  →  NotificationDecision.evaluate");
        }
    }
}
