package demo;

import demo.common.domain.valueobject.TradeType;
import demo.personal.application.ports.input.PendingQuotes.Evaluation;
import demo.personal.application.ports.input.QuoteRequestHandler.Submission;
import demo.personal.domain.PurchaseOffer;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;

final class IntegratedWalkthrough {
    static void runCases(PrintStream out) {
        out.println("1. 저장한 판매가로 구매가가 바뀔 때마다 비교");
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 150000, false);
            book.observe(TradeType.BUYING, 120000, false);
            var history = book.observe(TradeType.BUYING, 100000, false).history();
            out.printf("판매가 변경 %d건 · 구매가 변경 %d건 · 차액 %s%n",
                    history.stream().map(Notebook.Spread::sellingUpdateId).distinct().count(),
                    history.stream().map(Notebook.Spread::buyingUpdateId).distinct().count(),
                    history.stream().map(Notebook.Spread::amountWon).sorted()
                            .map(amount -> String.format(Locale.KOREA, "%,d원", amount)).toList());
        }

        out.println("가격 반영 취소 · 구매가 100,000원 승인 보류 → 판매가 150,000원 승인");
        for (long latest : List.of(120000L, 100000L)) {
            try (Notebook book = new Notebook(false)) {
                var held = book.observe(TradeType.BUYING, 100000, true);
                var sale = book.observe(TradeType.SELLING, 150000, false);
                var collection = book.collectOnly(latest);
                var cancelled = book.resume();
                out.printf(Locale.KOREA, "새 수집 %,d원 · %s · %s %s%n",
                        latest, collection.equals(held.collectionId()) ? "같은 수집" : "수집 번호 변경",
                        held.replacementId().equals(cancelled.replacementId()) ? "보류한 변경" : "다른 변경",
                        cancelled.status());
                out.printf("승인 거절 사유 · %s%n", String.join(", ", cancelled.reasons()));
                out.printf(Locale.KOREA, "시장 구매가 %s · 판매 승인 시 차액 %,d원 · 이력 %s%n",
                        java.util.Objects.toString(cancelled.activePrice(), "없음"),
                        sale.history().getFirst().amountWon(), sale.history().equals(cancelled.history()) ? "유지" : "변경");
                printCaseResult(book, latest, out);
            }
        }

        out.println("2. 회원별 재계산 · 구매 기준가와 판매가 모두 120,000원");
        for (var discounts : List.of(List.of(5000L, 16000L), List.of(16000L))) {
            try (Notebook book = new Notebook(false)) {
                book.settings(5000, 5000, true);
                book.observe(TradeType.SELLING, 120000, false);
                book.observe(TradeType.BUYING, 120000, false);
                out.printf("할인 없이 접수한 후보 %d건%n", book.request().size());
                var offer = new PurchaseOffer(120000, discounts);
                var selected = book.buy(offer, false);
                var candidate = selected.history().getFirst();
                out.printf(Locale.KOREA, "할인 목록 %s · 선별가 %,d원 · 후보 차액 %,d원%n",
                        discounts.stream().map(won -> String.format(Locale.KOREA, "%,d원", won)).toList(),
                        candidate.buyingWon(), candidate.amountWon());
                printCaseResult(book, offer.baseWon(), out);
            }
        }
    }

    private static void printCaseResult(Notebook book, long baseWon, PrintStream out) {
        book.request();
        var profits = new java.util.StringJoiner(" · ");
        for (Evaluation row : book.evaluate()) {
            var notification = row.notification();
            if (notification.quote() instanceof Quote.Calculated quote) {
                profits.add(String.format(Locale.KOREA, "%s 수익 %,d원", row.request().memberId(), quote.profitWon()));
                out.printf(Locale.KOREA, "%s · 할인 한도 %,d원 · 적용 %,d원 · 수익 %,d원 · 기준 %,d원%n",
                        row.request().memberId(), row.request().discountWon(), baseWon - quote.netCostWon(),
                        quote.profitWon(), notification.minimumProfitWon());
            } else {
                profits.add(row.request().memberId() + " 견적 거절");
                out.printf("%s · 견적 거절%n", row.request().memberId());
            }
        }
        var recipients = book.deliver().sent().stream().map(QuoteRequest.Key::memberId).toList();
        out.println(profits + " → 모의 전달 " + (recipients.isEmpty() ? "없음" : String.join(", ", recipients)));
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
