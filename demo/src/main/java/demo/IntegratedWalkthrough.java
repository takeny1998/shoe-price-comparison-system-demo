package demo;

import demo.common.domain.valueobject.TradeType;
import demo.notification.application.ports.input.service.PendingQuotes.Evaluation;
import demo.notification.application.ports.input.service.QuoteRequestHandler.Submission;
import demo.notification.domain.valueobject.PurchaseOffer;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;

final class IntegratedWalkthrough {
    static void run(String[] args, PrintStream out) {
        if (args.length != 3
                || !args[1].matches("[1-9][0-9]{0,8}")
                || !args[2].matches("[1-9][0-9]{0,8}")) {
            throw new IllegalArgumentException("구매가와 판매가는 1~9자리 양의 정수로 입력하세요.");
        }
        try (Notebook session = new Notebook(false)) {
            session.observe(TradeType.SELLING, Long.parseLong(args[2]), false);
            long baseWon = Long.parseLong(args[1]);
            PurchaseOffer offer = new PurchaseOffer(baseWon,
                    List.of(5000L, 16000L).stream().filter(discount -> discount < baseWon).toList());
            out.printf(Locale.KOREA, "구매 기준가 %,d원 · 선별가 %,d원%n", baseWon, offer.screeningPriceWon());
            Notebook.PriceChange result = session.buy(offer, false);
            out.printf("260 사이즈  →  차액 %d건%n", result.history().size());
            for (Notebook.Spread spread : result.history()) {
                out.printf(
                        Locale.KOREA,
                        "  판매 %,d원 − 구매 %,d원 = 차액 %,d원%n",
                        spread.sellingWon(),
                        spread.buyingWon(),
                        spread.amountWon());
            }
            List<Submission> submissions = session.request();
            if (submissions.isEmpty()) {
                out.println("공개할 차액이 없어 회원별 계산을 생략합니다.");
                return;
            }
            for (Submission submission : submissions) {
                out.printf(
                        Locale.KOREA,
                        "선별가 %,d원 · 판매 %,d원  →  후보 차액 %,d원%n",
                        submission.opportunity().buyingWon(),
                        submission.opportunity().sellingWon(),
                        submission.opportunity().spreadWon());
            }
            evaluateAndDeliver(session, out);
        }
    }

    private static void evaluateAndDeliver(Notebook session, PrintStream out) {
        for (Evaluation resultForMember : session.evaluate()) {
            demo.notification.demo.DemoApplication.printEvaluation(out, resultForMember, true, "요청 시 할인 한도");
        }
        Notebook.Delivery delivery = session.deliver();
        delivery.attempts().forEach(out::println);
        out.printf("전달 %d건%n", delivery.sent().size());
    }
}
