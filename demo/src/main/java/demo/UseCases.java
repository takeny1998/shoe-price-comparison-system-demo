package demo;

import demo.Notebook.MemberProgress;
import demo.Notebook.PriceChange;
import demo.Notebook.Spread;
import demo.common.domain.valueobject.TradeType;
import demo.notification.application.ports.input.service.PendingQuotes.Evaluation;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.valueobject.PurchaseOffer;
import demo.notification.domain.valueobject.Quote;

import org.jspecify.annotations.Nullable;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;

/** 따라 하기의 여섯 상황. 번호와 순서는 README, docs/demo.md, demo.ipynb와 같다. */
final class UseCases {
    static final int COUNT = 6;

    private final PrintStream out;

    private UseCases(PrintStream out) {
        this.out = out;
    }

    static void runAll(PrintStream out) {
        for (int number = 1; number <= COUNT; number++) {
            if (number > 1) {
                out.println();
            }
            run(number, out);
        }
    }

    static void run(int number, PrintStream out) {
        UseCases cases = new UseCases(out);
        switch (number) {
            case 1 -> cases.onePriceChanges();
            case 2 -> cases.newPriceArrivesWhileApplying();
            case 3 -> cases.sizeIsCorrected();
            case 4 -> cases.membersSeeTheSameProduct();
            case 5 -> cases.oneMemberFailsToSave();
            case 6 -> cases.oneDeliveryFails();
            default -> throw new IllegalArgumentException("1부터 " + COUNT + "까지의 번호를 고르세요.");
        }
    }

    private void onePriceChanges() {
        begin("1. 한쪽 가격만 바뀌었을 때", "구매가만 바뀌어도 판매가를 다시 수집하지 않고 비교합니다.");
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 150_000, false);
            step("판매가 15만 원을 한 번 수집합니다.");
            step("구매가가 12만 원에서 10만 원으로 바뀝니다.");
            book.observe(TradeType.BUYING, 120_000, false);
            List<Spread> history = book.observe(TradeType.BUYING, 100_000, false).history();
            long sales = history.stream().map(Spread::sellingUpdateId).distinct().count();
            result("차액 %s. 사용한 판매가 %d건", spreads(history), sales);
        }
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 150_000, false);
            PriceChange expired = book.buyExpired(100_000);
            step("같은 판매가에, 비교하는 시각에 유효기간이 끝나는 구매가 10만 원을 반영합니다.");
            result("저장된 구매가 %s, 차액 %s", won(expired.activePrice()), spreads(expired.history()));
        }
        reason("외부 응답을 기다리는 사이 수익 기회를 놓칠 것이라고 생각했습니다. 그래서 저장한 가격끼리 비교하고,",
                "오래된 가격은 유효기간으로 걸러 내게 했습니다.");
        without("매번 판매가까지 다시 조회해야 하고, 응답을 기다리는 사이 구매가가 또 바뀔 수 있습니다.",
                "유효기간을 보지 않으면 이미 만료된 10만 원으로 50,000원이 남는다고 알립니다.");
        code("시장: ComparisonDomainServiceImpl.compare");
        end("NotebookTest.INV_8_구매가만_바뀌면_같은_판매가로_다시_비교하고_만료된_구매가는_뺀다");
    }

    private void newPriceArrivesWhileApplying() {
        begin("2. 반영하는 사이 새 가격이 왔을 때", "지난 가격만 취소하고, 먼저 온 새 가격은 남깁니다.");
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.BUYING, 100_000, true);
            step("구매가 10만 원을 반영합니다.");
            messages(book);
            book.observe(TradeType.BUYING, 120_000, false);
            book.messages();
            step("10만 원이 최신인지 확인하기 전에, 12만 원이 먼저 수집돼 반영됩니다.");
            PriceChange late = book.resume();
            step("이제 10만 원이 최신인지 확인합니다.");
            messages(book);
            result("지금 구매가 %s. 시장은 이 가격을 10만 원 반영이 쓴 것이 아니라서 그대로 둡니다", won(late.activePrice()));
        }
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.BUYING, 100_000, false);
            book.observe(TradeType.BUYING, 120_000, true);
            book.messages();
            step("이번에는 10만 원 뒤에 12만 원을 반영하고, 13만 원은 수집만 됐습니다.");
            book.collectOnly(130_000);
            PriceChange late = book.resume();
            messages(book);
            result("지금 구매가 %s. 시장은 12만 원 반영이 쓴 가격을 이전 가격으로 되돌립니다", won(late.activePrice()));
            List<Spread> history = book.observe(TradeType.SELLING, 150_000, false).history();
            result("되돌린 가격은 지난 가격이라 비교에서 뺍니다. 차액 %s", spreads(history));
        }
        reason("보낸 알림은 취소할 수 없기 때문에, 회원에게 틀린 수익을 알리지 않는 것을 중요하게 봤습니다.",
                "그래서 비교하기 전에 다시 확인하고, 지난 가격이면 그 반영이 쓴 가격만 되돌리게 했습니다.");
        without("누가 쓴 가격인지 보지 않고 되돌리면, 먼저 반영된 12만 원까지 지워집니다.",
                "다시 확인하지 않으면, 13만 원이 나온 뒤에도 12만 원으로 계산해 10,000원을 더 남는다고 알립니다.");
        code("수집: CollectionDomainServiceImpl.approveReplacement",
             "교체: ReplacementApprovalSaga.rollback",
             "시장: UpdateDomainServiceImpl.cancelUpdate");
        end("NotebookTest.INV_7_늦은_거절_후_유지된_새_가격만_회원별_계산에_사용한다,",
                "NotebookTest.restoredPriceFromAnOlderCollectionCannotReachMemberQuotes");
    }

    private void sizeIsCorrected() {
        begin("3. 사이즈를 잘못 식별했을 때", "틀린 사이즈에 저장한 가격까지 지우고, 도중에 식별이 또 바뀌면 되돌립니다.");
        try (Notebook book = new Notebook(false)) {
            PriceChange purchase = book.observe(TradeType.BUYING, 100_000, false);
            List<Spread> before = book.observe(TradeType.SELLING, 150_000, false).history();
            step("260의 구매가 10만 원과 판매가 15만 원을 비교합니다.");
            result("260 차액 %s", spreads(before));
            PriceChange corrected = book.correctSize(purchase.collectionId());
            step("구매가의 사이즈를 265로 고칩니다.");
            result("260 구매가 %s. 이미 기록한 차액 %s", won(corrected.activePrice()), spreads(corrected.history()));
            List<Spread> other = book.sellCorrectedSize(160_000).history();
            step("265의 판매가 16만 원을 수집합니다.");
            result("265 차액 %s", spreads(other));
        }
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.BUYING, 100_000, false);
            book.identifyPurchase(265, true);
            book.identifyPurchase(260, false);
            PriceChange late = book.resume();
            step("이번에는 265로 옮긴 가격을 확인하기 전에, 260이 맞았다고 다시 식별합니다.");
            result("265로 옮긴 교체를 취소합니다. 260 구매가 %s", won(late.activePrice()));
        }
        reason("상품을 잘못 알아보는 일이 계속 생길 것이라고 예상했습니다. 그래서 식별을 고치면 가격을 다시 수집하지 않고",
                "새 교체를 시작하게 했습니다. 이미 기록한 차액은 그때의 근거로 남깁니다.");
        without("265 신발의 구매가를 260 신발의 판매가와 계속 비교해, 살 수 없는 사이즈로 알립니다.");
        code("수집: CollectionDomainServiceImpl.updateItem",
             "시장: UpdateDomainServiceImpl.createUpdate");
        end("NotebookTest.INV_8_사이즈를_고치면_이전_사이즈에서_빠지고_고친_사이즈로_비교한다");
    }

    private void membersSeeTheSameProduct() {
        begin("4. 같은 상품을 여러 회원이 볼 때", "같은 상품도 쓸 수 있는 할인으로 남는 회원에게만 알립니다.");
        try (Notebook book = new Notebook(false)) {
            book.settings("A", 5_000, 5_000, true);
            book.settings("B", 0, 5_000, true);
            book.observe(TradeType.SELLING, 120_000, false);
            step("A는 5천 원까지 할인받고 B는 할인이 없습니다. 최소 수익은 둘 다 5천 원입니다.");
            List<Spread> plain = book.observe(TradeType.BUYING, 120_000, false).history();
            step("구매가와 판매가가 모두 12만 원이고 할인이 없습니다.");
            result("남는 상품 %d건, 회원별 계산 %d건", plain.size(), requestCount(book));
            PurchaseOffer offer = new PurchaseOffer(120_000, List.of(5_000L, 16_000L));
            List<Spread> discounted = book.buy(offer, false).history();
            step("5천 원과 1만 6천 원 할인이 생깁니다.");
            result("가장 좋은 할인으로 차액 %s, 회원별 계산 %d건", spreads(discounted), requestCount(book));
            evaluateAndDeliver(book);
        }
        reason("할인이 회원마다 다르기 때문에, 자기에게도 남는 상품만 알리는 것을 중요하게 봤습니다.",
                "그래서 가장 좋은 할인으로 상품을 먼저 고르고, 각자 쓸 수 있는 할인으로 다시 계산하게 했습니다.");
        without("가장 좋은 할인으로 구한 16,000원을 그대로 알리면, A에게는 11,000원을 부풀리고 B에게는 남지 않는 상품을 알립니다.");
        code("회원별 알림: PurchaseOffer.screeningPriceWon",
             "회원별 알림: NotificationApplicationService.evaluateCurrent");
        end("NotebookTest.INV_11_최대_할인이_같아도_A가_쓸_수_있는_할인이_없으면_알리지_않는다");
    }

    private void oneMemberFailsToSave() {
        begin("5. 한 회원의 저장이 실패했을 때", "한 회원이 실패해도 다른 회원의 알림은 그대로 둡니다.");
        try (Notebook book = new Notebook(false)) {
            bothMembersQualify(book);
            List<MemberProgress> failed = book.failReservationForB();
            step("B의 알림을 저장할 때만 실패하게 합니다.");
            result("저장된 알림 %s", names(failed.stream()
                    .filter(MemberProgress::awaitingDelivery)
                    .map(MemberProgress::memberId)
                    .toList()));
            List<String> retried = book.evaluate().stream().map(row -> row.request().memberId()).toList();
            step("다시 실행합니다.");
            result("다시 계산한 회원 %s, 알림 %s", names(retried), deliver(book));
        }
        reason("한 회원의 실패가 다른 회원의 알림을 늦추면 안 된다고 판단했습니다.", "그래서 회원 한 명씩 계산하고 저장하게 했습니다.");
        without("B의 실패로 A의 알림까지 사라지고, 두 명을 모두 다시 계산합니다.");
        code("회원별 알림: NotificationApplicationService.evaluateCurrent");
        end("NotebookTest.INV_12_B의_전달_예약_저장에_실패하면_A의_판정과_예약을_유지하고_B만_재평가한다");
    }

    private void oneDeliveryFails() {
        begin("6. 알림 전송이 실패했을 때", "전송에 실패한 알림만 다시 보냅니다.");
        try (Notebook book = new Notebook(true)) {
            bothMembersQualify(book);
            book.evaluate();
            step("A의 첫 전송만 실패하게 합니다.");
            result("첫 번째 전송: 알림 %s", deliver(book));
            result("두 번째 전송: 알림 %s", deliver(book));
            result("세 번째 전송: 알림 %s", deliver(book));
        }
        reason("전송에 실패해도 회원이 알림을 놓치지 않아야 한다고 봤습니다. 그래서 보낼 알림을 저장해 두고",
                "실패한 알림만 다시 보내게 했습니다.");
        without("실패를 남기지 않으면 A는 알림을 받지 못하고, 모두 다시 보내면 B는 같은 알림을 두 번 받습니다.");
        code("회원별 알림: DeliveryOutboxScheduler.deliverPending");
        end("NotebookTest.INV_12_실패한_A만_다시_전달한다");
    }

    private void bothMembersQualify(Notebook book) {
        book.observe(TradeType.SELLING, 165_000, false);
        book.observe(TradeType.BUYING, 100_000, false);
        book.request();
        step("구매가 10만 원, 판매가 16만 5천 원입니다. A와 B 모두 최소 수익 5만 원을 넘습니다.");
    }

    private void evaluateAndDeliver(Notebook book) {
        for (Evaluation row : book.evaluate()) {
            if (row.notification().quote() instanceof Quote.Calculated quote) {
                result("회원 %s: 실구매가 %s, 수익 %s, 최소 수익 %s", row.request().memberId(),
                        won(quote.netCostWon()), won(quote.profitWon()), won(row.notification().minimumProfitWon()));
            }
        }
        result("알림 %s", deliver(book));
    }

    private static int requestCount(Notebook book) {
        return book.request().stream().mapToInt(batch -> batch.requests().size()).sum();
    }

    private static String deliver(Notebook book) {
        return names(book.deliver().sent().stream().map(QuoteRequest.Key::memberId).toList());
    }

    private static String names(List<String> members) {
        return members.isEmpty() ? "없음" : String.join(", ", members);
    }

    private static String spreads(List<Spread> history) {
        return history.isEmpty() ? "없음"
                : String.join(", ", history.stream().map(Spread::amountWon).sorted().map(UseCases::won).toList());
    }

    private static String won(@Nullable Long amount) {
        return amount == null ? "없음" : String.format(Locale.KOREA, "%,d원", amount);
    }

    private void begin(String title, String behavior) {
        out.println(title);
        out.println("확인    " + behavior);
    }

    private void step(String text) {
        out.println("상황    " + text);
    }

    private void messages(Notebook book) {
        book.messages().forEach(line -> out.println("메시지  " + line));
    }

    private void result(String format, Object... values) {
        out.println("결과    → " + String.format(Locale.KOREA, format, values));
    }

    private void reason(String... lines) {
        out.println("이유    " + String.join("\n        ", lines));
    }

    private void without(String... lines) {
        out.println("없다면  " + String.join("\n        ", lines));
    }

    private void code(String... places) {
        out.println("코드    " + String.join("\n        ", places));
    }

    private void end(String... tests) {
        out.println("테스트  " + String.join("\n        ", tests));
    }
}
