package demo.notification.demo;

import demo.common.messaging.MemoryMessageBus;
import demo.notification.application.ports.input.service.MemberSettings;
import demo.notification.application.ports.input.service.MemberSettings.Change;
import demo.notification.application.ports.input.service.PendingDeliveries;
import demo.notification.application.ports.input.service.PendingQuotes;
import demo.notification.application.ports.input.service.PendingQuotes.Evaluation;
import demo.notification.application.ports.input.service.QuoteRequestHandler;
import demo.notification.application.ports.input.service.QuoteRequestHandler.MarketPrices;
import demo.notification.application.ports.input.service.QuoteRequestHandler.Submission;
import demo.notification.container.NotificationConfiguration;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.Quote;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class DemoApplication {
    private static final MarketPrices DEFAULT_PRICES =
            MarketPrices.builder()
                    .opportunityId("기회-1")
                    .buyingWon(100_000)
                    .sellingWon(150_000)
                    .build();

    private enum Scenario {
        NORMAL, FIRST_DELIVERY_FAILS, UNSUBSCRIBE, CHANGE_SETTINGS
    }

    public static void main(String[] args) {
        if (System.getProperty("java.util.logging.config.file") == null) {
            java.util.logging.Logger.getLogger("").setLevel(java.util.logging.Level.WARNING);
        }

        int status = run(System.out, args);
        if (status != 0) System.exit(status);
    }

    static int run(PrintStream output, String... args) {
        if (args.length == 0 || (args.length == 1 && args[0].equals("member"))) {
            simulate(output, DEFAULT_PRICES, 5_000, 60_000, false, Scenario.NORMAL, args.length == 1);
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

        MarketPrices prices = DEFAULT_PRICES;
        if (args.length == 7) {
            for (int i = 5; i <= 6; i++) {
                if (!args[i].matches("[1-9][0-9]{0,8}")) {
                    output.printf("%s 오류 · 쉼표 없이 1~9자리 양의 정수를 입력하세요.%n", i == 5 ? "구매가" : "판매가");
                    return 2;
                }
            }

            prices =
                    MarketPrices.builder()
                            .opportunityId("기회-1")
                            .buyingWon(Long.parseLong(args[5]))
                            .sellingWon(Long.parseLong(args[6]))
                            .build();
        }

        simulate(output, prices, Long.parseLong(args[1]), Long.parseLong(args[2]),
                args[3].equals("1"), scenario, true);
        return 0;
    }

    private static void simulate(PrintStream output, MarketPrices prices,
                                 long memberADiscountWon, long memberBMinimumProfitWon, boolean memberCSubscribed,
                                 Scenario scenario, boolean showSteps) {
        List<Change> members =
                List.of(
                        Change.builder()
                                .memberId("A")
                                .subscribed(true)
                                .discountWon(memberADiscountWon)
                                .minimumProfitWon(50_000)
                                .deliveryAvailable(true)
                                .build(),
                        Change.builder()
                                .memberId("B")
                                .subscribed(true)
                                .discountWon(0)
                                .minimumProfitWon(memberBMinimumProfitWon)
                                .deliveryAvailable(true)
                                .build(),
                        Change.builder()
                                .memberId("C")
                                .subscribed(memberCSubscribed)
                                .discountWon(10_000)
                                .minimumProfitWon(30_000)
                                .deliveryAvailable(true)
                                .build());
        try (AnnotationConfigApplicationContext context =
                NotificationConfiguration.start(
                        output, scenario == Scenario.FIRST_DELIVERY_FAILS, new MemoryMessageBus())) {
            MemberSettings settings = context.getBean(MemberSettings.class);
            for (Change member : members) {
                settings.update(member);
            }

            Optional<Submission> submission = context.getBean(QuoteRequestHandler.class).request(prices);
            if (submission.isEmpty()) {
                output.println("공개할 차액이 없어 회원별 계산을 생략합니다.");
                return;
            }

            Opportunity opportunity = submission.get().opportunity();
            List<QuoteRequest> requests = submission.get().requests();
            if (showSteps) {
                output.printf(Locale.KOREA, "구매 %,d원 · 판매 %,d원  →  공개 차액 %,d원%n",
                        opportunity.buyingWon(), opportunity.sellingWon(), opportunity.spreadWon());
            } else {
                output.printf("공개 차액 %d원%n", opportunity.spreadWon());
            }

            output.printf("회원 %d명 중 견적 요청 %d건%n", members.size(), requests.size());

            if (showSteps) {
                List<String> memberIds = requests
                        .stream()
                        .map(QuoteRequest::memberId)
                        .toList();
                output.println("  계산 대상  →  " + memberIds);
            }

            if (scenario == Scenario.UNSUBSCRIBE) {
                output.println("  회원 A가 견적을 기다리던 중 구독을 해제했습니다.");
                settings.update(
                        Change.builder()
                                .memberId("A")
                                .subscribed(false)
                                .discountWon(memberADiscountWon)
                                .minimumProfitWon(50_000)
                                .deliveryAvailable(true)
                                .build());
            } else if (scenario == Scenario.CHANGE_SETTINGS) {
                Change current =
                        Change.builder()
                                .memberId("A")
                                .subscribed(true)
                                .discountWon(0)
                                .minimumProfitWon(60_000)
                                .deliveryAvailable(true)
                                .build();
                settings.update(current);
                output.printf(Locale.KOREA, "  견적 대기 중 A 설정 변경  →  할인 %,d원 · 최소 수익 %,d원%n",
                        current.discountWon(), current.minimumProfitWon());
            }

            for (Evaluation evaluation : context.getBean(PendingQuotes.class).processPending()) {
                printEvaluation(output, evaluation, showSteps, "요청 시 할인");
            }

            PendingDeliveries deliveries = context.getBean(PendingDeliveries.class);
            List<Key> sent = deliveries.deliverPending();
            output.printf("전달 %d건%n", sent.size());
            if (scenario == Scenario.FIRST_DELIVERY_FAILS) {
                List<Key> retried = deliveries.deliverPending();
                if (!retried.isEmpty()) {
                    output.printf("미전달 건만 다시 시도  →  추가 전달 %d건%n", retried.size());
                }
            }

            if (showSteps) {
                output.println(
                        "코드 보기  →  MemberApplicationService.request  → "
                            + " NotificationDomainServiceImpl.evaluate  →  Member.decideNotification");
            }
        }
    }

    public static void printEvaluation(PrintStream output, PendingQuotes.Evaluation evaluation, boolean showSteps, String discountLabel) {
        QuoteRequest request = evaluation.request();
        Notification result = evaluation.notification();
        Quote quote = result.quote();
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
                    output.printf(Locale.KOREA, "회원 %s  %s %,d원 · 평가 시 기준 %,d원%n",
                            request.memberId(), discountLabel, request.discountWon(), result.minimumProfitWon());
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
}
