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
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class DemoApplication {
    private static final Opportunity DEFAULT_OPPORTUNITY = new Opportunity("기회-1", 100_000, 150_000);

    private enum Scenario {
        NORMAL, FIRST_DELIVERY_FAILS, UNSUBSCRIBE, CHANGE_SETTINGS
    }

    public static void main(String[] args) {
        int status = run(System.out, args);
        if (status != 0) System.exit(status);
    }

    static int run(PrintStream output, String... args) {
        if (args.length == 0 || (args.length == 1 && args[0].equals("member"))) {
            simulate(output, DEFAULT_OPPORTUNITY, 5_000, 60_000, false, Scenario.NORMAL, args.length == 1);
            return 0;
        }
        if ((args.length != 5 && args.length != 7) || !args[0].equals("member")) {
            output.println("member 회원A할인 회원B최소수익 회원C구독(0/1) 회원A상황(0/1/2/3) [구매가 판매가]");
            return 2;
        }
        for (int i = 1; i <= 2; i++) {
            if (!args[i].matches("[0-9]{1,9}")) {
                output.printf("%s 오류 · 0원부터 999999999원까지 쉼표 없이 입력하세요.%n",
                        i == 1 ? "회원 A 할인액" : "회원 B 최소 수익");
                return 2;
            }
        }
        if (!args[3].matches("[01]")) {
            output.println("회원 C 구독 오류 · 구독하려면 1, 구독하지 않으려면 0을 입력하세요.");
            return 2;
        }
        final Scenario scenario;
        switch (args[4]) {
            case "0" -> scenario = Scenario.NORMAL;
            case "1" -> scenario = Scenario.FIRST_DELIVERY_FAILS;
            case "2" -> scenario = Scenario.UNSUBSCRIBE;
            case "3" -> scenario = Scenario.CHANGE_SETTINGS;
            default -> {
                output.println("회원 A 상황은 0(정상), 1(첫 전달 실패), 2(구독 해제), 3(할인과 최소 수익 변경) 중에서 고르세요.");
                return 2;
            }
        }
        var opportunity = DEFAULT_OPPORTUNITY;
        if (args.length == 7) {
            for (int i = 5; i <= 6; i++) {
                if (!args[i].matches("[1-9][0-9]{0,8}")) {
                    output.printf("%s 오류 · 쉼표 없이 1~9자리 양의 정수를 입력하세요.%n", i == 5 ? "구매가" : "판매가");
                    return 2;
                }
            }
            opportunity = new Opportunity("기회-1", Long.parseLong(args[5]), Long.parseLong(args[6]));
            if (opportunity.spreadWon() <= 0) {
                output.println("공개할 차액이 없어 회원별 계산을 생략합니다.");
                return 0;
            }
        }
        simulate(output, opportunity, Long.parseLong(args[1]), Long.parseLong(args[2]),
                args[3].equals("1"), scenario, true);
        return 0;
    }

    private static void simulate(PrintStream output, Opportunity opportunity,
                                 long memberADiscountWon, long memberBMinimumProfitWon, boolean memberCSubscribed,
                                 Scenario scenario, boolean showSteps) {
        var members = List.of(
                new Member("A", true, memberADiscountWon, 50_000, true),
                new Member("B", true, 0, memberBMinimumProfitWon, true),
                new Member("C", memberCSubscribed, 10_000, 30_000, true));
        var membersById = members.stream().collect(Collectors.toMap(Member::id, Function.identity()));
        var requests = new ArrayList<QuoteRequest>();
        new QuoteRequests().request(opportunity, members, requests::add);
        if (showSteps) {
            output.printf(Locale.KOREA, "구매 %,d원 · 판매 %,d원  →  공개 차액 %,d원%n",
                    opportunity.buyingWon(), opportunity.sellingWon(), opportunity.spreadWon());
        } else {
            output.printf("공개 차액 %d원%n", opportunity.spreadWon());
        }
        output.printf("회원 %d명 중 견적 요청 %d건%n", members.size(), requests.size());

        if (showSteps) {
            output.println("  계산 대상  →  " + requests.stream().map(QuoteRequest::memberId).toList());
        }
        if (scenario == Scenario.UNSUBSCRIBE) {
            output.println("  회원 A가 견적을 기다리던 중 구독을 해제했습니다.");
            membersById.put("A", new Member("A", false, memberADiscountWon, 50_000, true));
        } else if (scenario == Scenario.CHANGE_SETTINGS) {
            var current = new Member("A", true, 0, 60_000, true);
            membersById.put(current.id(), current);
            output.printf(Locale.KOREA, "  견적 대기 중 A 설정 변경  →  할인 %,d원 · 최소 수익 %,d원%n",
                    current.discountWon(), current.minimumProfitWon());
        }
        var notifications = new Notifications();
        for (var request : requests) {
            var quote = request.calculate();
            var result = notifications.evaluate(quote, membersById.get(request.memberId()));
            String decision = switch (result.decision()) {
                case ELIGIBLE -> "전달 적격";
                case BELOW_MINIMUM -> "최소 수익 미달";
                case NO_DESTINATION -> "전달 대상 없음";
                case NO_PROFIT -> "양수 수익 없음";
                case UNSUBSCRIBED -> "구독 해제";
                case QUOTE_REJECTED -> "견적 거절";
            };
            switch (quote) {
                case Quote.Calculated value -> {
                    if (showSteps) {
                        output.printf(Locale.KOREA, "회원 %s  요청 시 할인 %,d원 · 평가 시 기준 %,d원%n",
                                request.memberId(), request.discountWon(), result.minimumProfitWon());
                        output.printf(Locale.KOREA, "        판매 %,d원 − 실구매가 %,d원 = 수익 %,d원 → %s%n",
                                request.opportunity().sellingWon(), value.netCostWon(), value.profitWon(), decision);
                    } else {
                        output.printf("회원 %s 수익 %d원, 기준 %d원, %s%n",
                                request.memberId(), value.profitWon(), result.minimumProfitWon(), decision);
                    }
                }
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
