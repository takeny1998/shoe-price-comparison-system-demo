package demo;

import demo.common.domain.valueobject.TradeType;
import demo.personal.application.ports.input.PendingQuotes.Evaluation;
import demo.personal.application.ports.input.QuoteRequestHandler.Submission;
import demo.personal.domain.PurchaseOffer;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;

final class IntegratedWalkthrough {
    static void runCases(PrintStream out) {
        out.println("1. 가격 반영 취소 · 구매가 100,000원 승인 보류 → 판매가 150,000원 승인");
        for (long latest : List.of(120000L, 100000L)) {
            try (Notebook book = new Notebook(false)) {
                book.observe(TradeType.BUYING, 100000, true);
                var sale = book.observe(TradeType.SELLING, 150000, false);
                book.collectOnly(latest);
                var cancelled = book.resume();
                out.printf(Locale.KOREA, "새 수집 %,d원 · 보류한 변경 %s · 시장 구매가 %s%n",
                        latest, cancelled.status(), java.util.Objects.toString(cancelled.activePrice(), "없음"));
                out.printf(Locale.KOREA, "판매 승인 시 차액 %,d원 · 취소 후 같은 이력 %s%n",
                        sale.history().getFirst().amountWon(), sale.history().equals(cancelled.history()) ? "유지" : "변경");
                book.request();
                evaluateAndDeliver(book, out);
            }
        }

        out.println("2. 회원별 재계산 · 구매 기준가와 판매가 모두 120,000원");
        for (var discounts : List.of(List.of(5000L, 16000L), List.of(16000L))) {
            try (Notebook book = new Notebook(false)) {
                book.settings(5000, 5000, true);
                book.observe(TradeType.SELLING, 120000, false);
                book.observe(TradeType.BUYING, 120000, false);
                out.printf("할인 없이 접수한 후보 %d건%n", book.request().size());
                var selected = book.buy(new PurchaseOffer(120000, discounts), false);
                var candidate = selected.history().getFirst();
                out.printf(Locale.KOREA, "할인 목록 %s · 선별가 %,d원 · 후보 차액 %,d원%n",
                        discounts.stream().map(won -> String.format(Locale.KOREA, "%,d원", won)).toList(),
                        candidate.buyingWon(), candidate.amountWon());
                book.request();
                evaluateAndDeliver(book, out);
            }
        }
    }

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
            demo.personal.demo.DemoApplication.printEvaluation(out, resultForMember, true, "요청 시 할인 한도");
        }
        Notebook.Delivery delivery = session.deliver();
        delivery.attempts().forEach(out::println);
        out.printf("전달 %d건%n", delivery.sent().size());
    }
}
