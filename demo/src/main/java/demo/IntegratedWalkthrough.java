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
        out.println("1. 신발 가격비교 · 두 시장을 매번 기다리지 않고 저장한 판매가 150,000원 재사용");
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 150000, false);
            book.observe(TradeType.BUYING, 100000, true);
            book.observe(TradeType.BUYING, 120000, false);
            var previous = book.resume();
            out.printf(Locale.KOREA, "보류한 구매가 100,000원 %s → 승인된 구매가 %,d원 유지 · 다음 구매가 100,000원%n",
                    previous.status(), previous.activePrice());
            var history = book.observe(TradeType.BUYING, 100000, false).history();
            out.printf("판매가 변경 %d건 · 구매가 변경 %d건 · 차액 %s%n",
                    history.stream().map(Notebook.Spread::sellingUpdateId).distinct().count(),
                    history.stream().map(Notebook.Spread::buyingUpdateId).distinct().count(),
                    history.stream().map(Notebook.Spread::amountWon).sorted()
                            .map(amount -> String.format(Locale.KOREA, "%,d원", amount)).toList());
        }

        out.println("구매가 100,000원 승인 보류 중 판매가 150,000원 승인 · 최소 수익 A 50,000원 / B 60,000원");
        out.println("이전 구매가 반영을 취소하면 시장에 구매가는 남지 않습니다. 견적은 새로 수집한 구매가로 계산합니다.");
        for (long latest : List.of(120000L, 100000L)) {
            try (Notebook book = new Notebook(false)) {
                var held = book.observe(TradeType.BUYING, 100000, true);
                var sale = book.observe(TradeType.SELLING, 150000, false);
                var collection = book.collectOnly(latest);
                var cancelled = book.resume();
                out.printf(Locale.KOREA, "%s %,d원 → %s %s · 시장 구매가 %s · 기존 차액 %,d원 %s%n",
                        collection.equals(held.collectionId()) ? "같은 수집" : "새 수집", latest,
                        held.replacementId().equals(cancelled.replacementId()) ? "보류한 변경" : "다른 변경",
                        cancelled.status(), java.util.Objects.toString(cancelled.activePrice(), "없음"),
                        sale.history().getFirst().amountWon(), sale.history().equals(cancelled.history()) ? "유지" : "변경");
                book.request();
                printCaseResult(book, out);
            }
        }

        out.println("2. 회원별 수익 알림 · 최대 할인으로 후보 선별 후 회원별 재계산");
        out.println("구매·판매 각 120,000원 · 할인 한도 A 5,000원 / B 0원 · 최소 수익 A 5,000원 / B 60,000원");
        for (var discounts : List.of(List.<Long>of(), List.of(5000L, 16000L), List.of(16000L))) {
            try (Notebook book = new Notebook(false)) {
                book.settings(5000, 5000, true);
                book.observe(TradeType.SELLING, 120000, false);
                var offer = new PurchaseOffer(120000, discounts);
                var candidates = book.buy(offer, false).history();
                var submissions = book.request();
                int requests = submissions.stream().mapToInt(batch -> batch.requests().size()).sum();
                var spread = candidates.isEmpty() ? "" : String.format(Locale.KOREA,
                        " (차액 %,d원)", candidates.getFirst().amountWon());
                out.printf(Locale.KOREA, "할인 %s · 선별가 %,d원 → 후보 %d건%s · 견적 요청 %d건%n",
                        discounts.isEmpty() ? "없음" : discounts.stream()
                                .map(won -> String.format(Locale.KOREA, "%,d원", won)).toList(),
                        offer.screeningPriceWon(), candidates.size(), spread, requests);
                if (requests > 0) {
                    printCaseResult(book, out);
                }
            }
        }

        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 165000, false);
            book.observe(TradeType.BUYING, 100000, false);
            book.request();
            var afterFailure = book.failReservationForB();
            out.printf("별도 실험 · 구매 100,000원 / 판매 165,000원 · B 예약 저장 실패 → 남은 예약 %s%n",
                    afterFailure.stream().filter(Notebook.MemberProgress::awaitingDelivery)
                            .map(Notebook.MemberProgress::memberId).toList());
            var retried = book.evaluate().stream().map(row -> row.request().memberId()).toList();
            var sent = book.deliver().sent().stream().map(QuoteRequest.Key::memberId).toList();
            out.printf("재평가 %s → 모의 전달 %s · 한 번 더 실행하면 추가 전달 %d건%n",
                    retried, sent, book.deliver().sent().size());
        }
        out.println("시험과 구현 경로 · docs/testing.md");
    }

    private static void printCaseResult(Notebook book, PrintStream out) {
        var profits = new java.util.StringJoiner(" · ");
        for (Evaluation row : book.evaluate()) {
            if (row.notification().quote() instanceof Quote.Calculated quote) {
                profits.add(String.format(Locale.KOREA, "%s 실구매 %,d원 → 수익 %,d원",
                        row.request().memberId(), quote.netCostWon(), quote.profitWon()));
            } else {
                profits.add(row.request().memberId() + " 견적 거절");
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
