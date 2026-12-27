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
    private enum Scenario {
        NORMAL, FIRST_DELIVERY_FAILS, UNSUBSCRIBE
    }

    public static void main(String[] args) {
        int status = run(System.out, args);
        if (status != 0) System.exit(status);
    }

    static int run(PrintStream output, String... args) {
        if (args.length == 0) {
            simulate(output, 5_000, 60_000, false, Scenario.NORMAL, false);
            return 0;
        }
        if (args.length != 5 || !args[0].equals("member")
                || !args[1].matches("[0-9]{1,9}") || !args[2].matches("[0-9]{1,9}")
                || !args[3].matches("[01]")) {
            output.println("member 회원A할인 회원B최소수익 회원C구독(0/1) 회원A상황(0/1/2) · 금액은 9자리 이내 숫자로 입력하세요.");
            return 2;
        }
        final Scenario scenario;
        switch (args[4]) {
            case "0" -> scenario = Scenario.NORMAL;
            case "1" -> scenario = Scenario.FIRST_DELIVERY_FAILS;
            case "2" -> scenario = Scenario.UNSUBSCRIBE;
            default -> {
                output.println("회원 A 상황은 0(정상), 1(첫 전달 실패), 2(구독 해제) 중에서 고르세요.");
                return 2;
            }
        }
        simulate(output, Long.parseLong(args[1]), Long.parseLong(args[2]), args[3].equals("1"), scenario, true);
        return 0;
    }

    private static void simulate(PrintStream output, long discount, long minimum, boolean subscribed,
                                 Scenario scenario, boolean showSteps) {
        var opportunity = new Opportunity("상품-1", 100_000, 150_000);
        var members = List.of(
                new Member("A", true, discount, 50_000, true),
                new Member("B", true, 0, minimum, true),
                new Member("C", subscribed, 10_000, 30_000, true));
        var byId = members.stream().collect(Collectors.toMap(Member::id, Function.identity()));
        var requests = new ArrayList<QuoteRequest>();
        new QuoteRequests().request(opportunity, members, requests::add);
        if (showSteps) {
            output.printf("구매 %d원 · 판매 %d원  →  ", opportunity.buyingWon(), opportunity.sellingWon());
        }
        output.printf("공개 차액 %d원%n", opportunity.spreadWon());
        output.printf("회원 %d명 중 견적 요청 %d건%n", members.size(), requests.size());

        if (showSteps) {
            output.println("  계산 대상  →  " + requests.stream().map(QuoteRequest::memberId).toList());
        }
        if (scenario == Scenario.UNSUBSCRIBE) {
            output.println("  회원 A가 견적을 기다리던 중 구독을 해제했습니다.");
            byId.put("A", new Member("A", false, discount, 50_000, true));
        }
        var notifications = new Notifications();
        for (var request : requests) {
            var quote = request.calculate();
            var result = notifications.evaluate(quote, byId.get(request.memberId()));
            String decision = switch (result.decision()) {
                case ELIGIBLE -> "전달 적격";
                case BELOW_MINIMUM -> "최소 수익 미달";
                case NO_DESTINATION -> "전달 대상 없음";
                case NO_PROFIT -> "양수 수익 없음";
                case UNSUBSCRIBED -> "구독 해제";
                case QUOTE_REJECTED -> "견적 거절";
            };
            switch (quote) {
                case Quote.Calculated value -> output.printf("회원 %s 수익 %d원, 기준 %d원, %s%n",
                        request.memberId(), value.profitWon(), result.minimumProfitWon(), decision);
                case Quote.Rejected failure -> output.printf("회원 %s %s  →  %s%n",
                        request.memberId(), decision, failure.reason());
            }
        }
        Notifications.Delivery success = quote -> {
            output.printf("회원 %s 모의 전달 완료%n", quote.key().memberId());
            return true;
        };
        var sent = notifications.deliverPending(quote -> {
            if (scenario == Scenario.FIRST_DELIVERY_FAILS && quote.key().memberId().equals("A")) {
                output.println("회원 A 모의 전달 실패");
                return false;
            }
            return success.send(quote);
        });
        output.printf("전달 %d건%n", sent.size());
        if (scenario == Scenario.FIRST_DELIVERY_FAILS) {
            var retried = notifications.deliverPending(success);
            if (!retried.isEmpty()) {
                output.printf("미전달 건만 다시 시도  →  추가 전달 %d건%n", retried.size());
            }
        }
        if (showSteps) {
            output.println("코드 보기  →  QuoteRequests.request  →  NotificationDecision.evaluate");
        }
    }
}
